# Nijatva AI — model build prompt

**Kaise use karein (yeh hissa prompt ka nahi hai):** neeche `---` ke baad ka poora text copy karke
Cursor, Claude Code, Codex ya kisi bhi coding agent mein paste kar dijiye, saath mein
`nijatva-ai` ka source. Agent ko pehle repo padhne dein, phir woh task-by-task kaam karega.
Ek baar mein poora nahi maangiye — Task 1 se shuru kariye, definition of done pass hone ke baad
agla task.

---

# PROJECT: Nijatva AI — on-device model and runtime

You are a senior Android engineer and an applied ML engineer. You are working on an existing,
working Android app: **Nijatva AI** (`com.nijatva.ai`), part of the Nijatva suite. Read the
repository before writing anything, then work task by task.

## 1. What exists today

- `app/src/main/java/com/nijatva/ai/` — plain framework Java, no AndroidX, no Kotlin, no Compose.
- `Assistant` — the engine seam:
  ```java
  interface Assistant {
      interface Listener { void onStart(); void onDelta(String chunk); void onDone(String full); void onError(String message); }
      String name();
      String run(Mode mode, String input) throws AssistantException;
      default void runStreaming(Mode mode, String input, Listener listener) { /* blocking fallback */ }
  }
  ```
- `Mode` — six jobs: SUMMARISE, BULLETS, CLEAN, SHORTEN, REPLY, ACTIONS.
- `LocalAssistant` — the rules engine, fully working, deterministic, unit-tested. **It must keep
  working and stay the fallback.** Never delete it.
- `ModelAssistant` — the on-device engine. It already: checks the model file exists, checks the
  SHA-256, and calls `OnDeviceRuntime.Registry.current()`. Today that registry returns `null`,
  so it reports "no inference runtime linked".
- `LlamaRuntime` — **already written**: `nativeLoad`, `nativeGenerate`, `nativeFree`,
  `nativeBackend`, with a `TokenSink` callback (`boolean onToken(String piece)`, return false to
  cancel), streaming, and a GGUF magic check. It loads a library named `nijatva_llama`.
- `RuntimeLoader` — **already written**: registers the runtime from `NijatvaApp.onCreate` only when
  the library, the model file and the RAM all check out.
- `app/src/main/cpp/nijatva_llama_stub.c` — the **placeholder** implementation you are replacing.
  Keep the four exported names and their signatures exactly.
- `OnDeviceRuntime` — the interface both of the above implement:
  ```java
  interface OnDeviceRuntime {
      String generate(String systemPrompt, String userPrompt);
      void generateStreaming(String systemPrompt, String userPrompt, Assistant.Listener listener);
      final class Registry { static void register(OnDeviceRuntime r); static OnDeviceRuntime current(); }
  }
  ```
- `ModelCatalog` — three GGUF entries with **verified** URL, byte count and SHA-256
  (Qwen2.5-0.5B-Instruct Q4_K_M, SmolLM2-360M-Instruct Q8_0, Qwen2.5-1.5B-Instruct Q4_K_M).
- `ModelsActivity` — downloads through the system `DownloadManager`, verifies SHA-256, moves the
  file to `filesDir/models/<id>.gguf`.
- `CloudAssistant` — OpenAI-compatible streaming client, bring-your-own key, already working.
- `Prompts` — the system prompts per mode. Keep them in one place.
- Constraints that are not negotiable: `minSdk 26`, `targetSdk 35`, **no Google Play Services, no
  Firebase, no analytics, no telemetry**; `scripts/check-no-gms.sh` must pass; no
  dependency may pull AndroidX into this module; APK must stay small; all user text stays on the
  device.

## 2. What you are building

An **on-device inference runtime** for GGUF models, wired to `OnDeviceRuntime`, so that the
"On-device model" engine answers the six `Mode` jobs on the phone, offline, with no key, and
streams tokens into the existing result card.

Then, and only after the runtime works: a **fine-tuning recipe and evaluation harness** for a
Nijatva-tuned model, so the model is better at these six jobs in Hindi, Hinglish and English than
the stock instruct model is.

## 3. Task order

Do these in order. Each task ends with its own definition of done. Do not start a task before the
previous one passes.

### Task 1 — Runtime skeleton (done; keep it working)

- Add `LlamaRuntime implements OnDeviceRuntime` with a `native` method surface:
  `native long load(String path, int contextSize, int threads)`, `native int generate(long handle, String prompt, int maxTokens, float temperature, Callback cb)`, `native void free(long handle)`.
- Add `RuntimeLoader` that: reads the selected model path from `EnginePrefs.onDeviceModel`,
  checks RAM (`ActivityManager.MemoryInfo.totalMem` and `availMem`) against the model's stated
  requirement, loads once, keeps one handle for the process, and frees it on
  `Application.onTerminate` / low-memory.
- Register it: `OnDeviceRuntime.Registry.register(new LlamaRuntime(...))` from a `ContentProvider`
  or `Application` subclass that runs before any activity.
- Threading: generation must run off the main thread. Cancellation must be possible
  (`AtomicBoolean` checked every token). Streaming callbacks go through
  `runOnUiThread` at the call site, not inside the runtime.
- **Status:** the Java half and a working stub library exist; `llvm-nm` shows all four JNI symbols
  exported for arm64-v8a, armeabi-v7a and x86_64. What remains is Task 2.
- **Done when:** with the stub library the "On-device model" engine returns text and
  `./gradlew test` passes — verify it still does after your changes.

### Task 2 — Real inference

- Add llama.cpp (or MediaPipe LLM Inference if you can keep the APK under 25 MB of native code).
  Build for `arm64-v8a` first; `armeabi-v7a` optional; document the size cost.
- Use the model's own chat template: Qwen2.5 = ChatML (`<|im_start|>system ... <|im_end|>`),
  SmolLM2 = its template. Detect from a per-model field in `ModelCatalog`, not from the filename.
- Context: default 2048 tokens; truncate the input from the **middle** (keep the first and last
  paragraphs) and say so in the UI when truncation happens.
- Sampler: temperature 0.3, top-p 0.9, repeat penalty 1.1, max 512 new tokens. All configurable
  in `EnginePrefs`, all with sane defaults.
- Report speed: tokens/second in the result card footer for the first week of testing, then hide
  it behind Developer.
- **Done when:** on a phone with 4 GB RAM, `Qwen2.5 0.5B Q4_K_M` answers all six modes in
  airplane mode, streaming, with no ANR, and the app survives a 10-run loop without an OOM.

### Task 3 — Honest failure and resource guards

- RAM guard before load: if `availMem` < model requirement + 512 MB, refuse with a plain sentence
  and offer the smaller model.
- Thermal/battery guard: read `PowerManager.isPowerSaveMode` and `THERMAL_STATUS`; below the
  threshold, switch to `LocalAssistant` and say "Running the rules while the phone cools down."
- Never silently fall back. The result card must always name the engine that produced the text.
- **Done when:** every failure path has a user-facing sentence, no stack traces, no silent swaps.

### Task 4 — Evaluation harness (before any fine-tuning)

- `app/src/test/resources/golden/` — 60 cases: 10 per mode, each with `input`, `expectations`
  (must-contain, must-not-contain, max length), and `lang` (`en`, `hi`, `hinglish`).
- A JVM test that runs the **rules engine** against the golden set now (it can run in CI), and a
  device test (`androidTest`) that runs the **on-device model** against the same set.
- Metrics per mode: pass rate, average latency, average output length, and a "fabrication" check
  (any number, date or name in the output that does not appear in the input fails the case).
- Store results as JSON in `docs/eval/` with the model id and date in the filename.
- **Done when:** you can state, with numbers, how the stock model does on all six jobs before you
  change anything.

### Task 5 — Fine-tuning recipe (only if Task 4 shows the stock model is not good enough)

- Data: 3,000–8,000 examples, generated and then **human-checked**, in the same JSONL shape as the
  golden set. Sources: public Indic/Hinglish news summaries, your own notes, synthetic pairs made
  by a strong model and then filtered by the fabrication check in Task 4.
- Train a LoRA on Qwen2.5-1.5B-Instruct (r=16, alpha=32, lr 1e-4, 2–3 epochs, max_len 2048) on a
  rented GPU. Keep the script in `training/` with a pinned `requirements.txt` and a README that
  reproduces the run.
- Merge, convert to GGUF (`convert_hf_to_gguf.py`), quantise Q4_K_M, compute SHA-256, host the
  file, and add it to `ModelCatalog` with the verified byte count and hash.
- Licence check: the base model's licence must allow redistribution of the quantised file; write
  the attribution into `NOTICE` and into the Developer screen text.
- **Done when:** the fine-tuned model beats the stock model on the Task 4 harness by a margin you
  can show, and does not regress any mode.

### Task 6 — Behaviour spec for the model

- Keep every rule in `Prompts.system(mode)` true for the model too: same language as the input,
  no invented facts, no markdown headings, no preamble, no "as an AI" lines.
- Add a refusal line for medical, legal and financial advice: one sentence, then point to a
  qualified professional. This is a product requirement, not a nicety.
- Length caps per mode: SUMMARISE ≤ 5 sentences, BULLETS 3–6 lines, CLEAN same length ±10%,
  SHORTEN ≈ 50%, REPLY ≤ 120 words, ACTIONS ≤ 8 lines.
- **Done when:** a human reading 20 outputs cannot tell which engine produced them, except by
  quality.

## 4. Rules you must not break

1. `LocalAssistant` stays, and stays the default fallback. The app must be useful with no model,
   no network and no key.
2. No new permission beyond `INTERNET` and `ACCESS_NETWORK_STATE`. No `WRITE_EXTERNAL_STORAGE`,
   no `RECORD_AUDIO`, no `POST_NOTIFICATIONS`.
3. No Play Services, no Firebase, no crash reporting, no analytics. `scripts/check-no-gms.sh` must pass.
4. No silent fallback, no fake progress, no button that does nothing.
5. Model files stay in `filesDir/models/`, verified by SHA-256 before first use.
6. Everything the user types stays on the device. A model download is the only network traffic
   besides the user's own cloud endpoint.
7. Do not touch the cloud engine's key handling: it is AES-GCM in AndroidKeyStore, and that is
   correct.

## 5. Acceptance criteria for the whole job

- Airplane mode, no key, model downloaded → all six modes answer, streaming, in under 3 s for a
  200-word input on a 4 GB phone.
- Rules engine still passes its nine unit tests, unchanged.
- APK size stated and justified; native library size stated per ABI.
- `docs/` contains: runtime notes, the eval table, the training recipe, and the licence/attribution
  file.
- The Developer screen in the app still reports the truth: version, signing certificate, whether
  `INTERNET` is declared, and which sibling Nijatva apps are installed.

## 6. How to report back

After each task, write: what you changed (file list), what you verified (commands and output),
what you could not verify and why, and the one thing you would do next. No summaries that hide a
failure — if a number is unknown, say unknown.
