# Nijatva AI — product and technical specification

**App name** Nijatva AI · **Package** `com.nijatva.ai` · **Version** 0.11.0
**minSdk** 26 · **targetSdk / compileSdk** 35
**Permissions** `INTERNET`, `ACCESS_NETWORK_STATE` — and nothing else

---

## 1. The promise

A text tool for the phone that works on what the user pastes: shorter, cleaner, or ready to edit.

It can answer three ways, and the user chooses:

1. **Rules on this device** — deterministic text rules. No network, no model, no key. The default.
2. **On-device model** — a GGUF model downloaded once, then run locally. No network after download.
3. **Cloud API** — the user's own key against any OpenAI-compatible endpoint. Best quality, needs
   internet, and the key never goes anywhere but that endpoint.

The result card always names the engine that produced the text. There is no silent fallback: if a
model is missing, a key is wrong, or a runtime is not linked, the app says so in one sentence.

## 2. Why three engines and not one

A cloud-only app contradicts the rest of the suite; a rules-only app cannot answer what people
actually want from an assistant. Keeping all three, explicitly chosen and explicitly labelled, is
the only honest arrangement: the phone-only path stays available to anyone, and the user decides
what leaves the device.

`Assistant` is the seam. `LocalAssistant`, `ModelAssistant` and `CloudAssistant` implement it, and
`EngineRouter` picks one. Adding a fourth engine means adding a class, not touching a screen.

## 3. The six jobs

| Mode | Rule engine | Prompt for a model |
|---|---|---|
| **Summarise** | Sentence scoring by summed content-word frequency over `sqrt(words + 2)`; top ⌈35%⌉ (2–6), original order, ≤ 700 chars | "summarise in at most five sentences, in the writer's order" |
| **Bullets** | Same selection, one bullet per line, 130 chars each | "3 to 6 short bullet points, each starting with `- `" |
| **Clean** | Collapse spaces, fix punctuation spacing, trim lines, capitalise sentence starts | "return the same text with spacing, punctuation and capitals fixed; change no wording" |
| **Shorten** | Filler-phrase table, then whole sentences until ~60% of the original | "rewrite at about half the length, keep every fact and number" |
| **Reply** | Signal words (thanks / meeting / question / statement) pick a template; topic = up to four content words | "write a short reply the user can edit and send" |
| **Actions** | Sentences containing a task marker; fallback to existing list lines | "list only the things that need doing, one `- ` line each" |

Both engines share `Prompts.system(mode)` so the model answers in the same voice as the rules: same
language as the input, no invented facts, no markdown headings, no preamble.

## 4. Screens

**Chat (launcher).** Top bar: a drawer button and the engine pill. Middle: the conversation —
your text right-aligned on a surface bubble, the answer left, with Copy / Share / Save / Shorter
under it. Bottom: a rounded composer with the input, a `+` that opens the six-job picker, the
current job as a pill, the system speech recogniser behind a microphone, and a round send button
that becomes a stop button while an answer streams.

**Empty state.** The suite mark, one line ("Summarise, rewrite, shorten or draft — all on this
phone."), and the six jobs as suggestions that set the mode.

**Drawer.** App name and engine, New chat, the last eight runs (tap to reopen), History, Models,
AI engine, Settings, version. Slides in over a scrim; back closes it.

**Settings.** Identity card with the engine badge; Engine / Models / Cloud key; an appearance
switch (Light · Dark · System) that writes `SignatureTheme`; data (history count, clear with a
confirm); about (how it works, developer). A footer carries the suite line and the version.

**Library.** One search box (inputs, answers, project names), three views — All, Starred, Projects —
and a long-press menu: star, move to a project, delete. Projects can be created, renamed and deleted;
deleting a project keeps its runs and unfiles them.

**Attachments.** The `+` sheet offers Camera (`ACTION_IMAGE_CAPTURE`, MediaStore output on API 29+,
thumbnail below), Photos (`ACTION_PICK_IMAGES` on 33+, `ACTION_GET_CONTENT` below) and Files
(`ACTION_OPEN_DOCUMENT` for text, Markdown, CSV, JSON). No permission is requested for any of them.

An image is downscaled to 1024 px, re-encoded at JPEG 80 and sent as an `image_url` data part, which
any vision-capable OpenAI-compatible model accepts. On the rules engine or a text-only model the app
refuses with a sentence rather than sending something that cannot be read. On-device OCR is not
built yet.

**Engine, Models, Cloud API, History.** Unchanged from 0.4.0: pick an engine, download and verify a
model, store a key, browse the last fifty runs.

**Intake.** `ACTION_PROCESS_TEXT` and `ACTION_SEND` put the text in the composer.

## 5. Models

| id | File | Bytes | SHA-256 (verified 20 Nov 2026) |
|---|---|---|---|
| `qwen05` | Qwen2.5-0.5B-Instruct Q4_K_M | 491,400,032 | `74a4da8c…d7a9db` |
| `indus11` | Indus-1.1B Q4_K_M (Project Indus) | 764,720,960 | `6e93d59c…eb5de83` |
| `smollm360` | SmolLM2-360M-Instruct Q8_0 | 386,404,992 | `48ab3034…752001` |
| `qwen15` | Qwen2.5-1.5B-Instruct Q4_K_M | 1,117,320,736 | `6a1a2eb6…4e9407e` |

### Prompt styles

| Family | Format | Context | System role |
|---|---|---|---|
| Qwen2.5, SmolLM2 | ChatML (`<|im_start|>system … <|im_end|>`) | 2048 | yes |
| Project Indus 1.1B | `<s>उपयोगकर्ता … </s> <s>सहायक` | 1024 | **no** — instructions are folded into the user turn |

Indus is Tech Mahindra's model, trained on Hindi and its dialects, distributed under the
**Project Indus Model Licence Agreement (May 2024)**: use, reproduction, redistribution and
modification are permitted royalty-free, and a redistribution must carry a copy of the agreement.
The app therefore shows the licence, names it on the model card, and requires one explicit
acceptance before the download starts.

Downloads use the system `DownloadManager` (survives the app being killed, shows a notification,
stops on its own without a network). On completion the file is hashed; only a match is moved into
`filesDir/models/<id>.gguf`, anything else is deleted. `EnginePrefs` remembers the download id, so
progress survives the screen closing.

### The runtime

`LlamaRuntime` implements `OnDeviceRuntime` over four JNI functions (`nativeLoad`,
`nativeGenerate`, `nativeFree`, `nativeBackend`). `RuntimeLoader`, called from
`NijatvaApp.onCreate`, registers it only when: the library is present, the chosen file exists with
the right size, and `totalMem` covers the model's `ramBytes` plus 384 MB of headroom. Context is
2048 tokens; threads are `min(4, cores)`; `PromptFormat` builds ChatML and trims the middle of a
paste that would not fit.

This build links a **placeholder** library (`cpp/nijatva_llama_stub.c`), built for
`arm64-v8a`, `armeabi-v7a` and `x86_64`. It validates the GGUF magic and streams a marked echo, so
the load/generate/stream/cancel/free path is exercised end to end; the result card shows
`(stub)`. Swapping in llama.cpp is one file, with the four signatures unchanged.

## 6. The API key

- Stored as AES-256-GCM ciphertext in preferences; the AES key is generated inside
  **AndroidKeyStore** and never leaves it (`SecurePrefs`).
- A factory reset or a restore to another phone loses the keystore, so the key is gone and the user
  types it again. That is the correct behaviour, not a bug.
- Sent only as `Authorization: Bearer …` to the endpoint the user typed. No Nijatva server exists.
- **Test** performs a real one-line request so a bad key, URL or model name fails immediately with
  the provider's own message, translated into a sentence: 401 → "the API key was refused",
  404 → "endpoint or model not found", 429 → "rate limited or out of quota", 5xx → "provider error".

## 7. Data

- `filesDir/history.json` — at most 50 entries of `{mode, input, output, at}`.
- `filesDir/models/<id>.gguf` — downloaded models.
- Preferences: engine choice, endpoint, model names, download ids.
- No database, no cache, `allowBackup="false"`, no analytics, no crash reporting.

## 8. States

| State | Behaviour |
|---|---|
| Empty input | Toast; nothing runs. |
| Streaming | Run button disabled and labelled "Working…", text appears as it arrives. |
| Cloud error | Result cleared, the provider's reason shown in a toast. |
| Model missing | "X is not downloaded yet. Settings, AI engine, Models." |
| No runtime linked | Says so; does not fall back and pretend. |
| Hash mismatch | File deleted, message explains, download can be retried. |
| Theme or engine changed elsewhere | `onResume` compares and recreates the screen. |

## 9. What is next

1. Inference runtime (Task 1–3 of the model brief).
2. Evaluation harness before any fine-tuning (Task 4).
3. Threads instead of flat history; projects as folders; SAF export.

## 10. Testing

Nine JVM tests pin the rules engine. The cloud client, the downloader, the hash check and the key
storage are verified by reading the code and by the build; they cannot be exercised without a
device, and this document does not claim otherwise.
