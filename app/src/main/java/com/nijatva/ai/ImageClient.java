package com.nijatva.ai;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;

/**
 * One image, from an OpenAI-compatible {@code /images/generations} endpoint.
 *
 * <p>That shape is spoken by OpenAI, LocalAI and most proxies in front of a local ComfyUI or
 * Automatic1111, so the same client works whether the endpoint is on the internet or on the LAN.
 */
final class ImageClient {

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private ImageClient() {
    }

    /** Blocking. Call it off the UI thread. */
    static Bitmap generate(Context context, String prompt, String size) throws Exception {
        String key = ImageSettings.key(context);
        if (key == null || key.trim().isEmpty()) {
            throw new AssistantException("No image key yet. Add one in Settings, then Image generation.");
        }
        String base = ImageSettings.baseUrl(context);
        String url = base.endsWith("/") ? base + "images/generations" : base + "/images/generations";

        JSONObject body = new JSONObject();
        body.put("model", ImageSettings.model(context));
        body.put("prompt", prompt);
        body.put("n", 1);
        body.put("size", size);
        body.put("response_format", "b64_json");

        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setRequestMethod("POST");
        connection.setConnectTimeout(20000);
        // Image generation is slow; a minute and a half is a fair ceiling before giving up.
        connection.setReadTimeout(90000);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("Authorization", "Bearer " + key);

        byte[] payload = body.toString().getBytes(UTF8);
        connection.setFixedLengthStreamingMode(payload.length);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(payload);
        }

        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new AssistantException(explain(code, readAll(connection.getErrorStream())));
            }
            return decode(readAll(connection.getInputStream()));
        } finally {
            connection.disconnect();
        }
    }

    /** Package-private so the wording can be checked without a network. */
    static String explain(int code, String body) {
        String provider = providerMessage(body);
        String suffix = provider.isEmpty() ? "" : " (" + provider + ")";
        if (code == 401 || code == 403) {
            return "The image key was refused." + suffix;
        }
        if (code == 404) {
            return "No image endpoint at that address. Check the base URL and the model." + suffix;
        }
        if (code == 429) {
            return "Rate limited or out of credit at the image provider." + suffix;
        }
        if (code == 400) {
            return "The provider refused the request." + suffix;
        }
        return "The image provider answered " + code + "." + suffix;
    }

    private static Bitmap decode(String text) throws Exception {
        JSONArray data = new JSONObject(text).optJSONArray("data");
        if (data == null || data.length() == 0) {
            throw new AssistantException("The provider returned no image.");
        }
        JSONObject first = data.optJSONObject(0);
        if (first == null) {
            throw new AssistantException("The provider returned no image.");
        }
        String base64 = first.optString("b64_json", "");
        if (!base64.isEmpty()) {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
        }
        String link = first.optString("url", "");
        if (link.isEmpty()) {
            throw new AssistantException("The provider returned no image.");
        }
        return download(link);
    }

    private static Bitmap download(String link) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(link).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(45000);
        try (InputStream in = connection.getInputStream()) {
            Bitmap bitmap = BitmapFactory.decodeStream(in);
            if (bitmap == null) {
                throw new AssistantException("The image could not be read.");
            }
            return bitmap;
        } finally {
            connection.disconnect();
        }
    }

    private static String providerMessage(String body) {
        if (body == null || body.trim().isEmpty()) {
            return "";
        }
        try {
            JSONObject object = new JSONObject(body);
            JSONObject error = object.optJSONObject("error");
            if (error != null) {
                String message = error.optString("message", "");
                if (!message.isEmpty()) {
                    return shorten(message);
                }
            }
            String message = object.optString("message", "");
            if (!message.isEmpty()) {
                return shorten(message);
            }
        } catch (Exception ignored) {
            // Fall through to the raw body.
        }
        return shorten(body.trim());
    }

    private static String shorten(String text) {
        return text.length() > 200 ? text.substring(0, 200) : text;
    }

    private static String readAll(InputStream stream) {
        if (stream == null) {
            return "";
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, UTF8))) {
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                out.append(line);
            }
            return out.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /** The pixel box for a shape chip: square, portrait, landscape. */
    static String sizeFor(int index) {
        switch (index) {
            case 1:
                return "1024x1536";
            case 2:
                return "1536x1024";
            case 0:
            default:
                return "1024x1024";
        }
    }

    static String aspectLabel(int index) {
        switch (index) {
            case 1:
                return "2:3";
            case 2:
                return "3:2";
            case 0:
            default:
                return "1:1";
        }
    }
}
