# What Nijatva AI is still missing

An audit of v0.18.2 by reading the code and the build, not by running the app. Three kinds of gap:
things that **block real use**, things that make it feel **unfinished**, and things that are
**deliberately absent** because they need a server.

## A. Blocks real use

| # | Gap | Why it matters | Size |
|---|---|---|---|
| 1 | **The on-device engine is a stub.** Downloads, hashes, licences and RAM checks are real; the library behind `LlamaRuntime` only echoes the prompt. | "Download a model and use it offline" is the app's headline promise and it does not work yet. | Large — one C file plus a native build |
| 2 | **Never run on a device.** 54 JVM tests, zero instrumentation tests, no screenshot from the real app. | Layout, permissions, camera, downloads and TTS are all unproven. | Small to start, then continuous |
| 3 | **No release build.** `isMinifyEnabled = false`, no signing config, lint disabled (`abortOnError = false`). | The APK is debug-signed; it cannot be updated to a release build without uninstalling. | Small |
| 4 | **No repository.** The GitHub App has read-only access, so `nijatva-ai` does not exist and the CI workflow has never run. | Nothing is versioned or built anywhere but here. | One click by you |

## B. Makes it feel unfinished

| # | Gap | What a user notices |
|---|---|---|
| 5 | **No OCR.** Camera and Photos only work if the model in use reads images (cloud). A text-only model refuses, correctly, but the feature feels half there. | "Why can't it read my photo?" |
| 6 | **Only text-ish files.** `.txt`, `.md`, `.csv`, `.json`. No PDF, DOCX or XLSX — the formats people actually paste. | "It won't open my PDF." |
| 7 | **No message actions inside a bubble** beyond Copy/Share/Save/Shorter/Read aloud/Star/Move. No edit-and-resend, no regenerate, no branching. | ChatGPT habits do not carry over. |
| 8 | **No search inside a thread** (only across threads). | Long conversation, no way to find a line. |
| 9 | **No landscape or tablet layout.** Every screen is a single vertical column. | Rotate, and the composer eats the screen. |
| 10 | **No offline banner.** A failed request says "cannot reach", but nothing says the phone is offline before you type. |
| 11 | **No usage or cost display.** You cannot see how many tokens a provider billed. |
| 12 | **No Wi-Fi-only switch for model downloads** — a 1 GB file will happily use mobile data. |
| 13 | **No debounce on Discover** — a request per keystroke; only the ordering is guarded. |
| 14 | **No "export everything".** One conversation at a time only. |

## C. Deliberately absent (needs a backend)

Web search with citations, deep research, image generation, plugins, scheduled tasks, memory across
devices, usage limits and billing, model comparison, agents. Each of these is a button that would
lie without a server; the app says so in one dialog where the row exists.

## D. Technical debt

| # | Item | Note |
|---|---|---|
| 15 | **`usesCleartextTraffic="true"`** | Needed for a LAN Ollama over `http://`, but it applies to every host. A network-security config limited to private ranges would be tighter. |
| 16 | **Hindi strings are maintained by hand** | 150+ keys, parity checked by a script I run, not by the build. A missing translation would ship silently. |
| 17 | **No `lint` in CI** | `abortOnError = false` means nothing blocks on accessibility, unused resources or API misuse. |
| 18 | **Hand-rolled build here** (aapt2 + javac + d8) | The Gradle build in the repo is the real one and has never been executed; the APK you have was produced by a script, which is why the two could drift. |
| 19 | **Single `verifying` flag in Models** | One download at a time, so it cannot bite today. |
| 20 | **Draft is restored into a new thread** | The draft record has no thread id. |

## E. What is genuinely done

Chat with streaming and Stop; three engines plus Auto; threads with rename/pin/delete/replay and
search; Markdown rendering; attachments (camera, photos, files) with vision support; Library with
stars and projects; Markdown export; read-aloud and dictation; four verified model entries plus
Discover from Hugging Face with hash and RAM checks; provider profiles with per-provider keys;
retry on dropped connections; a model self-check with round-trip time; 54 tests; two permissions.

## F. The order I would work in

1. Run it on a phone. Everything above is guesswork until then.
2. llama.cpp behind `LlamaRuntime` — turns the headline promise into a fact.
3. Release signing + lint + the repository, so the app can be handed to someone else.
4. OCR, then PDF text extraction — the two attachment gaps people hit first.
5. Landscape layout, then in-thread search and edit-and-resend.
