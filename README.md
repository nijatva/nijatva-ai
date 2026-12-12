# Nijatva AI

**A text assistant for Android that can run three ways: built-in rules, a model you download once,
or your own cloud key.** `com.nijatva.ai` · minSdk 26 · v0.28.0

Part of the [Nijatva](https://nijatva.github.io) suite: small, single-purpose apps without
Google Play Services, accounts, ads or analytics.

---

## What it is

A chat-shaped screen over six fixed jobs. Type or paste, pick a job, and the answer streams into
the conversation; the drawer holds what you did before.

**Conversations.** Each chat is a thread with its own title, taken from the first thing you typed and
renameable. The drawer lists threads newest first with pinned ones on top; long-press a thread to
rename, pin or delete it. Opening one replays both sides of that conversation.

**Search and export.** The drawer has a search box over thread titles, questions and answers.
Long-press a thread for **Export as Markdown** — the whole conversation becomes one file through SAF,
with the mode and time on each turn, and nothing is copied anywhere else.

**Drawer and sheet.** The drawer follows the reference layout: title with a search toggle, then
icon rows — New chat, Library, Projects, Photos, Scheduled, Plugins — a Recents list, "See all…",
and a bottom bar with a Chat pill and an avatar that opens Settings. The `+` sheet is the same idea:
a circular icon tile and a bold label for Camera, Photos, Files, Plugins and **Think harder**.

Two of those rows are honest about their state: **Scheduled** and **Plugins** explain in one dialog
that they are not built, instead of doing nothing. **Think harder** is real — it keeps the reasoning
phase on for the next message.

**The screen.** A drawer on the left (New chat, recent threads, History, Models, AI engine, Settings),
a conversation in the middle with your text right-aligned and the answer left, and a rounded
composer at the bottom: `+` opens the job picker, the pill shows the current job, the microphone
dictates through the system recogniser, and the round button sends — or stops a running answer.
The empty state is the suite's mark, one line of what the app does, and six suggestions.

**Settings** is grouped cards: identity and engine badge, then Engine / Models / Cloud key, an
appearance switch (Light · Dark · System), data (history count, clear), and about (how it works,
developer). Nothing there is decorative.

The six jobs:

| Chip | What it does |
|---|---|
| **Ask** (default) | Answers the message directly — a question gets an answer, not a summary |
| **Summarise** | Keeps the highest-scoring sentences, in the order the writer used them |
| **Bullets** | The same selection, one short line each |
| **Clean** | Fixes spacing, punctuation spacing and sentence capitals |
| **Shorten** | Removes filler phrases, then keeps sentences until about 60% of the original |
| **Reply** | A reply draft matched to the message: thanks, a meeting, a question, or a statement |
| **Actions** | Pulls out the sentences that carry a task, a deadline or a "please" |

## Three engines

Settings → **AI engine**. The badge on the main screen always says which one answered.

| Engine | Network | Needs | What it is |
|---|---|---|---|
| **Rules on this device** | none | nothing | `LocalAssistant` — deterministic text rules, instant, works in airplane mode. The default, and the fallback. |
| **On-device model** | download only | ~370 MB – 1 GB free | A GGUF model downloaded once into app storage, run locally. Nothing leaves the phone after the download. |
| **Auto** | yes | at least one key | Picks a saved provider and model per message: short → fast, long → larger, Hindi → Indic, code → coding, image → vision. It prints the reason under the answer. |
| **Cloud API** | yes | your key | Any OpenAI-compatible endpoint — OpenAI, Sarvam, OpenRouter, vLLM, Ollama on your LAN. Streaming. |

## Making a Nijatva model

`docs/NIJATVA-MODELS.md` is the honest path from "we want our own model" to a file in the catalogue:
which base each variant should start from, the LoRA/quantise commands, the licences that travel with
each base, and the rule that nothing is called a Nijatva model until it beats its base on a measured
harness.

## Hardware fit

Every model card says whether this phone can hold it: **Fits this phone**, or the RAM it needs next
to the RAM you have. Discover asks before adding a file that is too large for the device. The check
is `totalMem` against the model's stated requirement — a refusal, not a promise of speed.

## On-device OCR

`+` → **Read text from a photo** now runs on the phone: Tesseract 4.9 with English and Hindi data
bundled in the APK (~5 MB of language data, ~20 MB of native libraries). No key, no network, no Play
Services. If the device reader finds nothing usable, the app falls back to a vision model — and says
which one it needs if none is set.

ML Kit was rejected on purpose: it pulls `play-services-base` and `play-services-basement`, and the
suite's store index refuses any APK whose dex contains `com/google/android/gms`.

## Discover

Models → **Discover models** searches Hugging Face's public API for GGUF repositories, opens one,
lists its `.gguf` files smallest first, and adds the one you pick to Models. Adding downloads
nothing: the model appears in Models, where its licence is shown and the download starts only after
you accept. A file that publishes a SHA-256 is verified against it; one that does not is verified by
byte count alone.

## Models

Settings → AI engine → **Models**. Three entries, each checked against its host on 20 November 2026:
the URL answers, the byte count matches, and the SHA-256 is the hash of the file itself.

| Model | Size | RAM | Notes |
|---|---|---|---|
| Qwen2.5 0.5B Instruct (Q4_K_M) | 469 MB | 2 GB | default; fastest, works on most phones |
| **Indus 1.1B (Project Indus, Q4_K_M)** | 729 MB | 2 GB | Hindi and its dialects; Tech Mahindra's model, its own licence |
| SmolLM2 360M Instruct (Q8_0) | 369 MB | 1.5 GB | smallest, English-focused |
| Qwen2.5 1.5B Instruct (Q4_K_M) | 1.04 GB | 3 GB | best quality, slower on mid-range |

Two prompt styles are in the catalogue. Qwen2.5 and SmolLM2 speak ChatML with a system role.
Project Indus has **no system role** — its turn markers are the Devanagari words
उपयोगकर्ता and सहायक — so the system prompt is folded into the user turn, and its context is
1024 tokens, not 2048. `PromptFormat` handles both; `PromptFormatTest` pins both shapes.

A model that carries its own terms shows them before the download starts: the licence is named,
one tap opens it, and accepting is a separate, deliberate action.

Downloads go through the system `DownloadManager`, so they survive the app being swiped away and
show a real notification. When the file lands, it is hashed and only then moved into
`filesDir/models/`; a file that does not match is deleted, not loaded.

## The conversation goes with the question

Each run sends the last six exchanges of that thread — the user's words and the model's answers — as
`user` / `assistant` messages before the new one. Without that, "kaise kaam karta hai" arrives with
nothing to refer to, and the model rightly calls the question incomplete. The rules engine ignores
history; the cloud and on-device engines use it, capped at twelve turns.

## Custom instructions

Settings → **Custom instructions** is a short piece of text sent to the model before every message —
language, tone, and what never to do. It is capped at 800 characters, stored on the phone, and
applies to the cloud and on-device engines. This is the strongest lever a user has over answer
quality, and it costs nothing.

## One prompt rule

The system prompt is written as **instructions**, never as a self-description. A model told "You are
Nijatva AI, a small assistant…" will happily repeat that sentence back as its answer, which is
exactly what happened in testing. `PromptsTest` now fails the build if that phrasing ever returns,
and the task modes tell the model to answer a question rather than insist there is no text.

## Attachments, library and voice

- **The `+` sheet** has the three things every assistant has: **Camera**, **Photos**, **Files**.
  Camera and Photos take or pick an image; Files opens the document picker for text, Markdown, CSV
  and JSON. None of them asks for a permission: the camera is the system camera app, the pickers
  hand over one file at a time.
- **Which models read images.** On Sarvam, `glm5.3-flash`, `gemma4` and `deepseekv4.1-flash-1017`
  accept text + image; `sarvam-105b` does not. When a text-only model refuses an image, the app says
  which model to switch to and offers it as one tap, instead of showing a raw 400.
- **Images go to a vision model.** A picked photo is downscaled to 1024 px, re-encoded as JPEG and
  sent with the text as an OpenAI `image_url` part — which works on any vision-capable endpoint.
  On the rules engine or a text-only model the app says so instead of pretending to read it. Reading
  text out of an image *on the device* is not built: that needs bundled ML Kit and about 10 MB more
  APK, and it is the next attachment step.
- **Library.** Every answer is saved. The Library screen has one search box over inputs, answers and
  project names, and three views: All, Starred, and by Project. Long-press an entry to star it, move
  it to a project, or delete it; long-press a project to rename or delete it (its runs stay, unfiled).
- **Read aloud.** Any answer can be spoken with the platform text-to-speech engine — offline, and no
  permission. The microphone in the composer dictates through the system recogniser, which also
  needs no permission of ours.

Projects are folders, not instructions: with no model behind them there is nothing honest for
instructions to do yet.

## Is it working?

Settings → **Check the model** sends one real request and reports the endpoint, model, whether a key
is stored, the HTTP status, the round-trip time in milliseconds and the first characters of the
answer. On the on-device engine it reports the file and the runtime instead. One tap answers the
question without a log or a screenshot.

## The runtime

`LlamaRuntime` is the on-device engine, implemented over a native library with four functions:

```java
long nativeLoad(String path, int contextSize, int threads);
int  nativeGenerate(long handle, String prompt, int maxTokens, float temperature, TokenSink sink);
void nativeFree(long handle);
String nativeBackend();
```

`RuntimeLoader` runs from `NijatvaApp.onCreate`: it checks that the library is present, that the
chosen model file exists, and that the phone has the model's RAM plus headroom, then registers the
runtime. If any check fails the registry stays empty and the engine screen says why — there is no
silent fallback.

**This build ships a placeholder library** (`app/src/main/cpp/nijatva_llama_stub.c`), not
llama.cpp. It checks the GGUF magic bytes, then streams a clearly marked echo of your prompt, which
proves the whole chain — load, generate, stream, cancel, free — on a real phone. The result card
labels it `(stub)`. Replacing that one C file with a llama.cpp binding, keeping the four signatures,
is the remaining work; `docs/MODEL_BUILD_PROMPT.md` is the brief, task by task.

## Regenerate, edit, and what a run cost

- **Regenerate** on any answer asks the same question again and appends a fresh answer.
- **Long-press a question** to edit it and send it again, as a new turn in the same conversation.
- **Settings → Usage** keeps the last 500 runs: engine, model, milliseconds, characters in and out,
  and whether it failed. No token count and no cost is invented — a client cannot see the provider's
  billing, and the screen says so.

## Kotlin + Compose frontend

The prototype is being adopted screen by screen. the whole Compose shell from the supplied Kotlin project now lives in this module under
`ai.nijatva.app`, and Settings → **New look (Kotlin, preview)** opens it while the Java screens are
ported. Its answers are still demo content: wiring it to the real engine is the next step. `docs/FRONTEND-PARITY.md` maps every prototype section to its Compose file and
says what is done and what is left.

This is the point where the app stops being "framework Java only": Compose needs AndroidX, so
`android.useAndroidX=true` and the Java-only claim is retired.

## Indus endpoint (API)

Settings → **Indus endpoint** takes three things: the address, the model id, and the key. The address
is forgiving on purpose — the bare host, the version root, or the full chat endpoint all become one
correct URL (`IndusEndpoint.normalise`, pinned by tests). The key goes into SecurePrefs, never into
BuildConfig, so nothing secret is compiled into the APK.

With an address and a key saved, the toggle in the new shell stops saying "no Indus model is ready":
requests go to that endpoint, and the model id you typed is the one sent. Without them, the shell
says so instead of pretending.

## Indus toggle

Indus is a model, not a library — there is no code to merge. The toggle in the new shell decides
where the next request goes: to Indus on the phone once a runtime can load it, to a provider that
serves an Indus model id, or nowhere. `Indus.route(...)` makes that choice and `Indus.explain(...)`
says it in one plain line, so the switch never claims to be doing something it is not. Its prompt
wrapping (no system role, a 1024-token window) is already in `Indus.wrap(...)`, ready for the day the
runtime exists.

## Studio (image generation)

A prompt in, one image out, through **your own** image endpoint — nothing is generated on the phone
and no Nijatva server is involved. Settings → **Image generation** takes a base URL, a model and a
key, kept separate from the chat provider so changing one never breaks the other. The Studio screen
offers three shapes (1:1, 2:3, 3:2), shows the image, and saves it as PNG through SAF.

It speaks the OpenAI `/images/generations` shape, which OpenAI, LocalAI and most proxies in front of
a local ComfyUI or Automatic1111 also speak — so the same screen works whether the endpoint is on the
internet or on your own network.

Video is not here yet: those APIs are asynchronous job queues (submit, poll, fetch), which needs its
own runner. On-device generation is not here either, and will not be until a diffusion runtime and a
1–2 GB model are a fair trade on a phone.

## Providers

More than one endpoint can be saved — Sarvam, OpenAI, DeepSeek, Groq, Mistral, OpenRouter, a local
Ollama, or a custom URL — each with its own key, encrypted separately. The Cloud API screen shows them
as chips: tap to switch, long-press to remove. One endpoint is active at a time; there is still no
Nijatva server in the middle. The app is what is multi-provider, not a backend.

Preset model ids are a starting guess and can be edited — providers rename their models.

## Cloud API

Settings → AI engine → **Cloud API**: base URL, model name, key.

- The key is encrypted with AES-256-GCM under a key held in **AndroidKeyStore**; only the
  ciphertext is stored in preferences, and the plaintext is sent only to the endpoint you typed.
  There is no Nijatva server in the middle.
- Requests are plain OpenAI `POST /chat/completions`, with `stream: true`; the reply is read as
  server-sent events and painted into the result card as it arrives.
- **Fast answers** (Settings, on by default) sends `reasoning_effort: low` so a summarising job is
  not billed for a chain of thought. If a provider does not know the field, the app retries once
  without it instead of failing.
- **Model ids, not labels.** "Sarvam 105B" is a dashboard label; the API wants `sarvam-105b`. The
  field normalises what you paste (lower case, spaces to hyphens), and the screen offers the exact
  ids for the host in the Base URL as one-tap chips.
- **Test** saves the fields and sends one tiny request, so a wrong URL, model name or key shows up
  immediately with the provider's own message.
- An `http://` base URL shows a warning: on a LAN that is sometimes what you want, but the key
  travels unencrypted.

## Permissions

```xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

Two, and no more. No storage permission (the model lives in app-private storage), no microphone,
no notifications permission (the DownloadManager owns its own). The rules engine and a downloaded
model work with the radio off.

## Build

Requires **JDK 17** and the **Android SDK with platform 35**.

The Appearance and Developer screens come from the suite's shared kit, which is not on a public
repository yet, so publish it once from a `nijatva-core` checkout:

```sh
git clone https://github.com/nijatva/nijatva-core.git ../nijatva-core
cd ../nijatva-core && ./gradlew :signature:publishToMavenLocal
```

Then, in this project:

```sh
echo "sdk.dir=/path/to/Android/Sdk" > local.properties
gradle assembleDebug        # or: gradle wrapper --gradle-version 8.9, then ./gradlew assembleDebug
```

The native library is built by Gradle through `externalNativeBuild` once you add the CMake file, or
by hand for a quick check:

```sh
$ANDROID_HOME/ndk/28.2.13676358/toolchains/llvm/prebuilt/linux-x86_64/bin/\
  aarch64-linux-android26-clang -shared -fPIC -O2 \
  -o app/src/main/jniLibs/arm64-v8a/libnijatva_llama.so \
  app/src/main/cpp/nijatva_llama_stub.c
```

The APK lands in `app/build/outputs/apk/debug/`. No Gradle wrapper binary is committed here, the
same as `nijatva-gallery` and `nijatva-camera`.

## How it is put together

```
app/src/main/java/com/nijatva/ai/
├── ChatActivity.java       drawer, conversation, composer, streaming, stop
├── EngineActivity.java     pick rules / on-device / cloud
├── ModelsActivity.java     download, verify, keep or delete a model
├── ApiKeyActivity.java     endpoint, model, key — and a real test call
├── LibraryActivity.java    search, starred, projects
├── HistoryActivity.java    the last fifty runs
├── SettingsActivity.java   grouped cards: engine, appearance switch, data, about
├── Assistant.java          the engine seam (with an optional streaming listener)
├── LocalAssistant.java     the six jobs as rules
├── ModelAssistant.java     on-device engine; refuses honestly when no runtime is linked
├── CloudAssistant.java     OpenAI-compatible client with SSE streaming
├── OnDeviceRuntime.java    the interface a llama.cpp / MediaPipe runtime implements
├── LlamaRuntime.java       the native engine: load, generate, stream, cancel, free
├── RuntimeLoader.java      RAM and file checks before a runtime is registered
├── PromptFormat.java       ChatML, with the middle of a long paste trimmed
├── NijatvaApp.java         registers the runtime before the first screen
├── Prompts.java            the system prompts per mode
├── EnginePrefs.java        engine choice, endpoint, model id
├── SecurePrefs.java        AES-GCM over AndroidKeyStore, for the API key
├── ModelCatalog.java       three GGUF entries with verified size and SHA-256
├── ModelStore.java         paths, hash verification, moving into private storage
├── ModelDownloader.java    DownloadManager wrapper with progress and cancel
├── Store.java              history in filesDir, no database
├── Ui.java                 four shapes and one palette, built in code
├── TextUtil.java           sentences, content words, scoring, trimming
└── Mode.java               the six jobs as an enum
```

```
app/src/main/cpp/nijatva_llama_stub.c   the placeholder native runtime (three ABIs)
```

No AndroidX, no Kotlin, no Compose, no database, no image loader.

## Suite rules this app follows

| Rule | Where it shows |
|---|---|
| `minSdk 26`, adaptive icon only, no PNG densities | `app/build.gradle.kts`, `res/mipmap-anydpi-v26` |
| One icon geometry: 96 units, 24-unit radius, 5-unit white stroke | `res/drawable/ic_launcher_foreground.xml` |
| Every app carries Appearance + Developer | `com.nijatva:signature`, Settings → Nijatva |
| No GMS, no Firebase, no sibling app dependency | no dependencies except the signature kit |
| Apps talk over intents, never artifacts | `ACTION_PROCESS_TEXT`, `ACTION_SEND` in and out |
| Hindi complete for every key | `res/values-hi/strings.xml` (87 keys, same as English) |

### Adding the GMS guard

**The guard lives in this repository now.** The suite's `no-gms-check` plugin and `nijatva-guard`
were removed, so the rule is enforced here instead: `scripts/check-no-gms.sh` unzips the APK and
fails if the dex carries `com/google/android/gms`, Firebase, ads, Play Core or a known tracker — the
same list the store's `index-policy.json` uses. CI runs it on the debug build and the release
workflow runs it before publishing.

## CI

`.github/workflows/build.yml` runs on every push and pull request: JDK 17, the signature kit from
`nijatva-core`, `scripts/check-permissions.sh`, the JVM tests, and a debug APK as an artifact.

`scripts/check-permissions.sh` is the guard that matters — it fails the build if the manifest ever
declares a permission beyond `INTERNET` and `ACCESS_NETWORK_STATE`. `docs/GITHUB-WORKFLOW.md` records
why the GitHub tooling stays outside the app, and the permission matrix for a GitHub App.

## Naksha

`docs/INSPIRATION-MAP.md` batata hai kiska code khula hai (aur kiska nahi), kaun sa pattern kahan se
lena hai, aur kya cheez bina backend ke ban hi nahi sakti.

## Releasing

`docs/RELEASE.md` has the whole path: the keystore, the four CI secrets, and the tag that produces a
signed APK attached to a GitHub Release. The store index refuses debug builds, so a release is the
only artifact that can be published. `LICENSE` is Apache-2.0, matching the suite.

## Tests

`app/src/test/java/com/nijatva/ai/` — thirteen JVM tests: nine pinning the rules
(`LocalAssistantTest`), four pinning the two prompt shapes (`PromptFormatTest`).

The nine rule tests:
order preserved in a summary, one bullet per line, exact output for a clean run, filler removed by
shorten, a reply that starts and ends correctly, actions found and correctly empty, blank input,
and Devanagari sentence splitting.

## What is next

1. Replace the stub native library with llama.cpp — `docs/MODEL_BUILD_PROMPT.md`, Task 2.
2. Threads instead of a flat history; projects as folders; export through SAF.
3. A fine-tuned model for the six jobs in Hindi, Hinglish and English, with the eval harness first.

## Licence

All rights reserved until a licence is added before the first release, as with `nijatva-notes`.
The name "Nijatva" and the app icon are not covered by any code licence — a fork must use its own
name and its own icon. The downloaded models keep their own licences: Qwen2.5 and SmolLM2 are
Apache-2.0, and the attribution belongs in `NOTICE` when they ship.

## Licence

Nijatva is free software: you can redistribute it and/or modify it under the terms of the
GNU General Public License as published by the Free Software Foundation, either version 3 of
the License, or (at your option) any later version.

It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
[LICENSE](LICENSE) file for the full text.
