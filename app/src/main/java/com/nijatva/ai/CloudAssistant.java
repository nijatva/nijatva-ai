package com.nijatva.ai;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Locale;

/**
 * Any OpenAI-compatible endpoint: OpenAI, Sarvam, OpenRouter, a vLLM box on the LAN, Ollama.
 *
 * <p>The key never leaves the phone except to the endpoint the user typed, and it is stored
 * encrypted (see {@link SecurePrefs}). Nothing is proxied through anyone else's server.
 */
final class CloudAssistant implements Assistant {

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final int CONNECT_TIMEOUT_MS = 20000;
    private static final int READ_TIMEOUT_MS = 180000;

    private final Context context;
    private final String baseUrl;
    private final String modelId;
    private final String apiKey;
    private volatile HttpURLConnection active;
    private volatile boolean cancelled;
    private boolean fast = true;

    CloudAssistant(Context context) {
        this.context = context.getApplicationContext();
        this.baseUrl = EnginePrefs.baseUrl(context);
        this.modelId = EnginePrefs.cloudModel(context);
        this.apiKey = EnginePrefs.apiKey(context);
        this.fast = EnginePrefs.fastAnswers(context);
    }

    /** One request against a provider and model chosen for this message. */
    CloudAssistant(Context context, Providers.Profile profile, String model) {
        this.context = context.getApplicationContext();
        this.baseUrl = profile.baseUrl == null || profile.baseUrl.trim().isEmpty()
                ? EnginePrefs.DEFAULT_BASE_URL : profile.baseUrl.trim();
        this.modelId = model;
        this.apiKey = Providers.key(context, profile.id);
        this.fast = EnginePrefs.fastAnswers(context);
    }

    /** "Think harder": keep the reasoning phase on for this run. */
    CloudAssistant setFast(boolean value) {
        this.fast = value;
        return this;
    }

    @Override
    public String name() {
        return modelId + " · cloud";
    }

    @Override
    public void cancel() {
        cancelled = true;
        HttpURLConnection connection = active;
        if (connection != null) {
            try {
                connection.disconnect();
            } catch (Exception ignored) {
                // Already closed.
            }
        }
    }

    @Override
    public String run(Mode mode, String input) {
        cancelled = false;
        return request(mode, input, null, null, false, null);
    }

    @Override
    public void runStreaming(Mode mode, String input, Listener listener) {
        cancelled = false;
        listener.onStart();
        try {
            String full = request(mode, input, null, null, true, listener);
            listener.onDone(full);
        } catch (AssistantException e) {
            listener.onError(e.getMessage());
        } catch (Exception e) {
            listener.onError(describe(e));
        }
    }

    /** Sends the text with an image attached, as the OpenAI vision shape. */
    void runWithImageStreaming(Mode mode, String input, String imageDataUrl, Listener listener) {
        runWithImageStreaming(mode, input, imageDataUrl, null, listener);
    }

    void runWithImageStreaming(Mode mode, String input, String imageDataUrl,
                               java.util.List<Turn> history, Listener listener) {
        cancelled = false;
        listener.onStart();
        try {
            String full = request(mode, input, imageDataUrl, history, true, listener);
            listener.onDone(full);
        } catch (AssistantException e) {
            listener.onError(e.getMessage());
        } catch (Exception e) {
            listener.onError(describe(e));
        }
    }

    // ------------------------------------------------------------------ request

    /**
     * A provider that does not know `reasoning_effort` answers 400. Rather than guess which
     * endpoints accept it, send it, and drop it once if the server objects.
     */
    @Override
    public void runStreaming(Mode mode, String input, java.util.List<Turn> history, Listener listener) {
        cancelled = false;
        listener.onStart();
        try {
            String full = request(mode, input, null, history, true, listener);
            listener.onDone(full);
        } catch (AssistantException e) {
            listener.onError(e.getMessage());
        } catch (Exception e) {
            listener.onError(describe(e));
        }
    }

    private String request(Mode mode, String input, String imageDataUrl, java.util.List<Turn> history,
                           boolean streaming, Listener listener) {
        boolean useFast = fast;
        final int[] deltas = {0};
        Listener counting = listener == null ? null : new Listener() {
            @Override
            public void onStart() {
                listener.onStart();
            }

            @Override
            public void onDelta(String chunk) {
                deltas[0]++;
                listener.onDelta(chunk);
            }

            @Override
            public void onDone(String full) {
                listener.onDone(full);
            }

            @Override
            public void onError(String message) {
                listener.onError(message);
            }
        };

        for (int attempt = 0; ; attempt++) {
            try {
                return requestOnce(mode, input, imageDataUrl, history, streaming, counting, useFast);
            } catch (AssistantException error) {
                String message = error.getMessage() == null
                        ? "" : error.getMessage().toLowerCase(Locale.ROOT);
                if (useFast && message.contains("reasoning")) {
                    useFast = false;
                    continue;
                }
                // A dropped connection before any text arrived is worth one more try.
                if (attempt == 0 && deltas[0] == 0 && isTransient(message)) {
                    sleepQuietly();
                    continue;
                }
                throw error;
            }
        }
    }

    /** Phone networks drop; a retry costs a second and saves the user a re-typed prompt. */
    static boolean isTransient(String message) {
        if (message == null) {
            return false;
        }
        String text = message.toLowerCase(Locale.ROOT);
        return text.contains("cannot reach")
                || text.contains("connection abort")
                || text.contains("connection reset")
                || text.contains("broken pipe")
                || text.contains("timed out")
                || text.contains("timeout")
                || text.contains("network is unreachable")
                || text.contains("connection closed");
    }

    private void sleepQuietly() {
        try {
            Thread.sleep(600);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String requestOnce(Mode mode, String input, String imageDataUrl, java.util.List<Turn> history,
                               boolean streaming, Listener listener, boolean fast) {
        String key = apiKey;
        if (key == null || key.isEmpty()) {
            throw new AssistantException("No API key yet. Add one in Settings, then AI engine.");
        }
        if (input == null || input.trim().isEmpty()) {
            return "";
        }

        HttpURLConnection connection = null;
        try {
            URL url = new URL(endpoint());
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", streaming ? "text/event-stream" : "application/json");
            connection.setRequestProperty("Authorization", "Bearer " + key);
            // Sarvam's native header. Every other OpenAI-compatible server ignores it.
            connection.setRequestProperty("api-subscription-key", key);
            active = connection;

            JSONObject body = new JSONObject();
            body.put("model", modelId);
            body.put("stream", streaming);
            body.put("temperature", 0.3);
            if (fast) {
                body.put("reasoning_effort", "low");
            }
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "system")
                    .put("content", Prompts.system(mode, EnginePrefs.customInstructions(context))));
            if (history != null) {
                int from = Math.max(0, history.size() - 10);
                for (int i = from; i < history.size(); i++) {
                    Turn turn = history.get(i);
                    if (turn == null || turn.text == null || turn.text.trim().isEmpty()) {
                        continue;
                    }
                    messages.put(new JSONObject()
                            .put("role", turn.user ? "user" : "assistant")
                            .put("content", TextUtil.trimTo(turn.text, 4000)));
                }
            }
            if (imageDataUrl == null) {
                messages.put(new JSONObject().put("role", "user").put("content", input));
            } else {
                JSONArray parts = new JSONArray();
                parts.put(new JSONObject().put("type", "text").put("text", input));
                parts.put(new JSONObject().put("type", "image_url")
                        .put("image_url", new JSONObject().put("url", imageDataUrl)));
                messages.put(new JSONObject().put("role", "user").put("content", parts));
            }
            body.put("messages", messages);

            byte[] payload = body.toString().getBytes(UTF8);
            connection.setFixedLengthStreamingMode(payload.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(payload);
                out.flush();
            }

            int code = connection.getResponseCode();
            String contentType = connection.getContentType();
            if (code < 200 || code >= 300) {
                throw new AssistantException(httpMessage(code, readAll(connection.getErrorStream())));
            }

            boolean serverStreams = contentType != null && contentType.contains("event-stream");
            if (streaming && serverStreams) {
                return readStream(connection.getInputStream(), listener);
            }
            // Some servers ignore `stream` and answer with one JSON body. Accept that.
            return readWhole(connection.getInputStream());
        } catch (AssistantException e) {
            throw e;
        } catch (java.net.SocketTimeoutException e) {
            throw new AssistantException("The server took too long to answer. Try a shorter text or another model.");
        } catch (java.net.UnknownHostException e) {
            throw new AssistantException("Cannot reach " + host() + ". Check the base URL and your connection.");
        } catch (Exception e) {
            throw new AssistantException(describe(e));
        } finally {
            active = null;
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * One real request, reported in plain lines: what was sent, what came back, and the first
     * characters of the answer. Used by the Test button.
     */
    String diagnose() {
        StringBuilder report = new StringBuilder();
        String key = apiKey;
        report.append("endpoint  ").append(endpoint()).append('\n');
        report.append("model     ").append(modelId).append('\n');
        report.append("key       ").append(key == null || key.isEmpty()
                ? "missing" : "saved, " + key.length() + " characters").append('\n');

        HttpURLConnection connection = null;
        long started = System.currentTimeMillis();
        try {
            connection = (HttpURLConnection) new URL(endpoint()).openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            connection.setRequestProperty("Accept", "application/json");
            if (key != null && !key.isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + key);
                connection.setRequestProperty("api-subscription-key", key);
            }
            JSONObject body = new JSONObject();
            body.put("model", modelId);
            body.put("stream", false);
            body.put("temperature", 0.3);
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "user").put("content", "Reply with the single word: ok"));
            body.put("messages", messages);
            byte[] payload = body.toString().getBytes(UTF8);
            connection.setFixedLengthStreamingMode(payload.length);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(payload);
                out.flush();
            }

            int code = connection.getResponseCode();
            long elapsed = System.currentTimeMillis() - started;
            report.append("http      ").append(code).append('\n');
            report.append("time      ").append(elapsed).append(" ms\n");
            report.append("type      ").append(connection.getContentType()).append('\n');

            String text = code >= 200 && code < 300
                    ? readAll(connection.getInputStream())
                    : readAll(connection.getErrorStream());
            if (text.length() > 400) {
                text = text.substring(0, 400) + "…";
            }
            report.append("body      ").append(text.replaceAll("\\s+", " ").trim());
        } catch (Exception e) {
            report.append("error     ").append(e.getClass().getSimpleName())
                    .append(": ").append(e.getMessage());
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return report.toString();
    }

    private String endpoint() {
        String base = baseUrl;
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        return base.endsWith("/") ? base + "chat/completions" : base + "/chat/completions";
    }

    private String host() {
        try {
            return new URL(baseUrl).getHost();
        } catch (Exception e) {
            return "the server";
        }
    }

    /** Reads `data: {...}` lines until [DONE]. A server that ignores `stream` still works. */
    private String readStream(InputStream stream, Listener listener) throws Exception {
        StringBuilder full = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, UTF8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith(":")) {
                    continue;
                }
                if (!trimmed.startsWith("data:")) {
                    continue;
                }
                String data = trimmed.substring(5).trim();
                if ("[DONE]".equals(data) || cancelled) {
                    break;
                }
                String delta = deltaOf(data);
                if (delta.isEmpty()) {
                    continue;
                }
                full.append(delta);
                if (listener != null) {
                    listener.onDelta(delta);
                }
            }
        }
        if (full.length() == 0) {
            throw new AssistantException("The server sent no text. Check the model name in Settings.");
        }
        return full.toString().trim();
    }

    private String readWhole(InputStream stream) throws Exception {
        String text = readAll(stream);
        JSONObject json = new JSONObject(text);
        JSONArray choices = json.optJSONArray("choices");
        if (choices == null || choices.length() == 0) {
            throw new AssistantException("The server answered without any choices.");
        }
        JSONObject message = choices.getJSONObject(0).optJSONObject("message");
        String content = message == null ? "" : message.optString("content", "");
        if (content.trim().isEmpty()) {
            throw new AssistantException("The server returned an empty answer.");
        }
        return content.trim();
    }

    private String deltaOf(String data) {
        try {
            JSONObject json = new JSONObject(data);
            JSONArray choices = json.optJSONArray("choices");
            if (choices == null || choices.length() == 0) {
                return "";
            }
            JSONObject delta = choices.getJSONObject(0).optJSONObject("delta");
            if (delta != null) {
                return delta.optString("content", "");
            }
            JSONObject message = choices.getJSONObject(0).optJSONObject("message");
            return message == null ? "" : message.optString("content", "");
        } catch (Exception e) {
            return "";
        }
    }

    /** The provider's own words, when it sends them, are more useful than ours. */
    private String providerMessage(String body) {
        if (body == null) {
            return "";
        }
        try {
            JSONObject json = new JSONObject(body);
            JSONObject error = json.optJSONObject("error");
            if (error != null) {
                String message = error.optString("message", "");
                if (!message.isEmpty()) {
                    return message;
                }
            }
            String message = json.optString("message", "");
            if (!message.isEmpty()) {
                return message;
            }
        } catch (Exception ignored) {
            // Not JSON; fall through to the raw text.
        }
        return "";
    }

    private String httpMessage(int code, String body) {
        String hint;
        String providerFirst = providerMessage(body).toLowerCase(Locale.ROOT);
        if (code == 400 && providerFirst.contains("image")) {
            String alternative = ModelSuggestions.visionModel(baseUrl);
            return "This model cannot read images."
                    + (alternative == null ? "" : " Switch the model to " + alternative + " in Settings, AI engine.")
                    + " (" + providerMessage(body) + ")";
        }
        if (code == 401 || code == 403) {
            hint = "The API key was refused. Check it in Settings.";
        } else if (code == 404) {
            hint = "That endpoint or model was not found. Use the exact model id, for example "
                    + "sarvam-105b, not the display name.";
        } else if (code == 429) {
            hint = "Rate limited or out of quota. Wait a moment, or check your provider plan.";
        } else if (code >= 500) {
            hint = "The provider had a server error. Try again in a minute.";
        } else {
            hint = "The server refused the request.";
        }
        String provider = providerMessage(body);
        String detail = !provider.isEmpty() ? provider
                : (body == null ? "" : body.replaceAll("\\s+", " ").trim());
        if (detail.length() > 180) {
            detail = detail.substring(0, 180) + "…";
        }
        return hint + (detail.isEmpty() ? "" : " (" + code + ": " + detail + ")");
    }

    private String readAll(InputStream stream) {
        if (stream == null) {
            return "";
        }
        try (InputStream in = stream) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return new String(buffer.toByteArray(), UTF8);
        } catch (Exception e) {
            return "";
        }
    }

    private String describe(Exception e) {
        String message = e.getMessage();
        String lower = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (lower.contains("abort") || lower.contains("reset") || lower.contains("broken pipe")
                || lower.contains("connection closed")) {
            return "The connection dropped before the answer arrived. Try again.";
        }
        if (lower.contains("timeout") || lower.contains("timed out")) {
            return "The server took too long. Try a shorter text, or another model.";
        }
        return message == null || message.isEmpty() ? "The request failed." : message;
    }
}
