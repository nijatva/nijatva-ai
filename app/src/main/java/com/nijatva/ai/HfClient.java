package com.nijatva.ai;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/**
 * Hugging Face's public API, used for one thing: finding GGUF files a phone can actually run.
 *
 * <p>Search and file listing are public; a gated repository simply fails to download later and the
 * app says so. Nothing here needs a token.
 */
final class HfClient {

    static final class Repo {
        final String id;
        final long downloads;

        Repo(String id, long downloads) {
            this.id = id;
            this.downloads = downloads;
        }
    }

    static final class Gguf {
        final String path;
        final long bytes;
        final String sha256;

        Gguf(String path, long bytes, String sha256) {
            this.path = path;
            this.bytes = bytes;
            this.sha256 = sha256;
        }
    }

    private static final Charset UTF8 = Charset.forName("UTF-8");

    private HfClient() {
    }

    static List<Repo> search(String query) throws Exception {
        String url = "https://huggingface.co/api/models?filter=gguf&limit=20&sort=downloads&direction=-1";
        if (query != null && !query.trim().isEmpty()) {
            url += "&search=" + URLEncoder.encode(query.trim(), "UTF-8");
        }
        JSONArray array = new JSONArray(get(url));
        List<Repo> repos = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object == null) {
                continue;
            }
            String id = object.optString("modelId", object.optString("id", ""));
            if (id.isEmpty()) {
                continue;
            }
            repos.add(new Repo(id, object.optLong("downloads", 0L)));
        }
        return repos;
    }

    /** The .gguf files in a repository, smallest first, with the hash Hugging Face stores for LFS. */
    static List<Gguf> files(String repoId) throws Exception {
        JSONArray array = new JSONArray(get("https://huggingface.co/api/models/" + repoId + "/tree/main"));
        List<Gguf> files = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject object = array.optJSONObject(i);
            if (object == null) {
                continue;
            }
            String path = object.optString("path", "");
            if (!path.toLowerCase(java.util.Locale.ROOT).endsWith(".gguf")) {
                continue;
            }
            long size = object.optLong("size", 0L);
            String sha = "";
            JSONObject lfs = object.optJSONObject("lfs");
            if (lfs != null) {
                sha = lfs.optString("oid", "");
            }
            files.add(new Gguf(path, size, sha));
        }
        java.util.Collections.sort(files, new java.util.Comparator<Gguf>() {
            @Override
            public int compare(Gguf left, Gguf right) {
                return Long.compare(left.bytes, right.bytes);
            }
        });
        return files;
    }

    static String downloadUrl(String repoId, String path) {
        return "https://huggingface.co/" + repoId + "/resolve/main/" + path;
    }

    private static String get(String url) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new java.io.IOException("HTTP " + code + " from " + url);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), UTF8))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                return body.toString();
            }
        } finally {
            connection.disconnect();
        }
    }
}
