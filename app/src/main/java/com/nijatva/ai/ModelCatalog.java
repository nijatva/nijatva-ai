package com.nijatva.ai;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The models the app offers to download. Every entry was checked against the host on
 * 20 November 2026: the URL answers, the byte count matches, and the SHA-256 is the hash of
 * the file itself, so a corrupted or swapped download is refused rather than loaded.
 *
 * <p>Two prompt styles are in use. Qwen2.5 and SmolLM2 speak ChatML with a system role.
 * Project Indus has no system role at all — its turn markers are the Devanagari words
 * उपयोगकर्ता and सहायक — so the system prompt is folded into the user turn.
 */
final class ModelCatalog {

    static final String DEFAULT_ID = "qwen05";

    /** ChatML: <|im_start|>system … <|im_end|> … assistant. */
    static final int CHATML = 0;
    /** Project Indus: <s>उपयोगकर्ता … </s> <s>सहायक. No system role. */
    static final int INDUS = 1;

    static final class Model {
        final String id;
        final String label;
        final String url;
        final long bytes;
        final String sha256;
        final String note;
        /** Rough RAM the phone needs to keep this model resident and still be usable. */
        final long ramBytes;
        final int promptStyle;
        final int contextSize;
        final String licenceName;
        final String licenceUrl;

        Model(String id, String label, String url, long bytes, String sha256, String note,
              long ramBytes, int promptStyle, int contextSize, String licenceName, String licenceUrl) {
            this.id = id;
            this.label = label;
            this.url = url;
            this.bytes = bytes;
            this.sha256 = sha256;
            this.note = note;
            this.ramBytes = ramBytes;
            this.promptStyle = promptStyle;
            this.contextSize = contextSize;
            this.licenceName = licenceName;
            this.licenceUrl = licenceUrl;
        }
    }

    private static final String APACHE = "Apache-2.0";

    /** Models the user added from a URL; they live beside the built-in ones. */
    private static final List<Model> CUSTOM = new ArrayList<>();

    private static final List<Model> MODELS = Arrays.asList(
            new Model("qwen05",
                    "Qwen2.5 0.5B Instruct",
                    "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
                    491400032L,
                    "74a4da8c9fdbcd15bd1f6d01d621410d31c6fc00986f5eb687824e7b93d7a9db",
                    "469 MB · 2 GB RAM · fastest, works on most phones",
                    2L * 1024 * 1024 * 1024, CHATML, 2048, APACHE,
                    "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF"),
            new Model("indus11",
                    "Indus 1.1B (Project Indus)",
                    "https://huggingface.co/vividh111/Indus-1.1B-GGUF/resolve/main/Indus-1.1B-Q4_K_M.gguf",
                    764720960L,
                    "6e93d59ccc7deddd8419ce449e1f733f92e20c46a2dd2e7f179ea00aceb5de83",
                    "729 MB · 2 GB RAM · Hindi and its dialects, Tech Mahindra",
                    2L * 1024 * 1024 * 1024, INDUS, 1024,
                    "Project Indus Model Licence Agreement (May 2024)",
                    "https://huggingface.co/vividh111/Indus-1.1B-GGUF/tree/main"),
            new Model("smollm360",
                    "SmolLM2 360M Instruct",
                    "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF/resolve/main/smollm2-360m-instruct-q8_0.gguf",
                    386404992L,
                    "48ab3034d0dd401fbc721eb1df3217902fee7dab9078992d66431f09b7750201",
                    "369 MB · 1.5 GB RAM · smallest, English-focused",
                    1536L * 1024 * 1024, CHATML, 2048, APACHE,
                    "https://huggingface.co/HuggingFaceTB/SmolLM2-360M-Instruct-GGUF"),
            new Model("qwen15",
                    "Qwen2.5 1.5B Instruct",
                    "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/qwen2.5-1.5b-instruct-q4_k_m.gguf",
                    1117320736L,
                    "6a1a2eb6d15622bf3c96857206351ba97e1af16c30d7a74ee38970e434e9407e",
                    "1.04 GB · 3 GB RAM · best quality, slower on mid-range",
                    3L * 1024 * 1024 * 1024, CHATML, 2048, APACHE,
                    "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF")
    );

    private ModelCatalog() {
    }

    static List<Model> all() {
        List<Model> everything = new ArrayList<>(MODELS);
        everything.addAll(CUSTOM);
        return everything;
    }

    static Model byId(String id) {
        for (Model model : all()) {
            if (model.id.equals(id)) {
                return model;
            }
        }
        return MODELS.get(0);
    }

    /** Reads the user's own models from disk once per process. */
    static void loadCustom(android.content.Context context) {
        CUSTOM.clear();
        String raw = context.getSharedPreferences("nijatva_ai_models", android.content.Context.MODE_PRIVATE)
                .getString("custom", null);
        if (raw == null) {
            return;
        }
        try {
            org.json.JSONArray array = new org.json.JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                org.json.JSONObject object = array.optJSONObject(i);
                if (object == null) {
                    continue;
                }
                CUSTOM.add(new Model(
                        object.optString("id", ""),
                        object.optString("label", "Model"),
                        object.optString("url", ""),
                        object.optLong("bytes", 0L),
                        object.optString("sha256", ""),
                        object.optString("note", ""),
                        object.optLong("ramBytes", 0L),
                        object.optInt("promptStyle", CHATML),
                        object.optInt("contextSize", 2048),
                        object.optString("licenceName", ""),
                        object.optString("licenceUrl", "")));
            }
        } catch (Exception ignored) {
            // A broken list simply means no custom models.
        }
    }

    static void addCustom(android.content.Context context, Model model) {
        CUSTOM.add(model);
        saveCustom(context);
    }

    static void removeCustom(android.content.Context context, String id) {
        List<Model> kept = new ArrayList<>();
        for (Model model : CUSTOM) {
            if (!model.id.equals(id)) {
                kept.add(model);
            }
        }
        CUSTOM.clear();
        CUSTOM.addAll(kept);
        saveCustom(context);
    }

    private static void saveCustom(android.content.Context context) {
        org.json.JSONArray array = new org.json.JSONArray();
        for (Model model : CUSTOM) {
            org.json.JSONObject object = new org.json.JSONObject();
            try {
                object.put("id", model.id);
                object.put("label", model.label);
                object.put("url", model.url);
                object.put("bytes", model.bytes);
                object.put("sha256", model.sha256);
                object.put("note", model.note);
                object.put("ramBytes", model.ramBytes);
                object.put("promptStyle", model.promptStyle);
                object.put("contextSize", model.contextSize);
                object.put("licenceName", model.licenceName);
                object.put("licenceUrl", model.licenceUrl);
            } catch (Exception ignored) {
                continue;
            }
            array.put(object);
        }
        context.getSharedPreferences("nijatva_ai_models", android.content.Context.MODE_PRIVATE)
                .edit().putString("custom", array.toString()).apply();
    }
}
