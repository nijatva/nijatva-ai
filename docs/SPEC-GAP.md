# Nijatva AI — spec gap map

The 604-line "complete AI super app" specification, section by section, against what is actually
in this repository today (v0.8.0). Three states only: **built**, **offline-buildable** (next work,
no backend), **backend** (cannot be honest without a server).

| § | Section | State | What exists / what is missing |
|---|---|---|---|
| 2 | Architecture | built | Java, framework views, no AndroidX. One deliberate difference from the brief: no AIDL/Shelter here — this app owns no other app's profile. |
| 3 | Home dashboard | partly | Composer, suggestions, recent runs, engine pill. Model selector, pinned chats, images: missing. |
| 4 | Chat experience | mostly | Streaming, stop, copy, share, read aloud, regenerate-by-mode, history. Missing: multiple conversations with titles, edit-and-resend, branching, pin, archive, rename. |
| 4 | Content rendering | built | Markdown: headings, bullets, quotes, fenced code (monospace + tint), bold, inline code. Missing: tables, LaTeX, syntax colouring, citations. |
| 5 | Model management | partly | Four models with verified size and SHA-256; cloud model is a text field. A fetched catalogue needs a backend. |
| 6 | AI modes | partly | Six text jobs (summarise, bullets, clean, shorten, reply, actions) on three engines. Missing: search, research, images, coding, agent, translation (the last is a different app in the suite). |
| 7 | Composer | built | Text, camera, photos, files, attachment chip, voice, mode picker, send, stop. Missing: draft preservation across restarts, tool selector, search toggle. |
| 8 | Web search / research | backend | Needs a search API and a citation store. Nothing faked. |
| 9 | Image workspace | backend | Needs an image API. Today an image can be *read* by a vision model, not generated. |
| 10 | Voice | mostly | Dictation via the system recogniser, read aloud via TTS, both permission-free. Missing: voice selection, interruption, realtime. |
| 11 | Files and knowledge | partly | Text, Markdown, CSV, JSON read through SAF. PDF/DOCX/XLSX need a parser — backend or a large library. No on-device OCR yet. |
| 12 | Projects and memory | partly | Projects (create, rename, delete, move runs) and a starred library. Missing: project instructions (nothing to apply them to without a model), memory. |
| 13 | GitHub workspace | backend | Deliberately outside the app: `docs/GITHUB-WORKFLOW.md`. The repository side is CI + PRs. |
| 14 | Settings | mostly | Engine, models, key, appearance switch, data, about, developer. Missing: notifications, usage, billing, connected apps — all of which need accounts. |
| 15 | Design system | built | `Ui` primitives, `SignatureTheme` tokens, four surfaces, three accents, adaptive icon. No Compose, by choice. |
| 16 | UX | mostly | Empty, loading, error, retry, keyboard-aware composer, drawer animation. Missing: haptics, pull-to-refresh, swipe actions. |
| 17 | Backend | backend | Not built. The app speaks directly to the user's own endpoint; there is no Nijatva server, by design. |
| 18 | Security | partly | Key in AndroidKeyStore (AES-GCM), two permissions, CI guard, no analytics. Server-side items do not apply because there is no server. |
| 19 | Phases | — | Phases 1–3, 7 (partly), 11 are done; 4–6, 8–10 need a backend. |
| 20 | Acceptance | — | The rule this repo already follows: no dead buttons, no fake integrations, no keys in the APK. |

## The one decision the brief avoids

Section 2 says "AI provider integration must happen through a secure backend" and section 18 says
"never expose provider API keys in the Android application". This app does the opposite: **the key
is the user's own, typed by them, encrypted in AndroidKeyStore, and sent only to the endpoint they
chose.** That is not a shortcut — it is a different product decision:

- With a backend, every user needs an account, and the operator pays for tokens.
- Without one, the user brings a key and pays their provider directly; there is nothing to leak
  from a server because there is no server.

Both are defensible. They cannot both be true in one app, so this repository takes the second and
says so in the README, in the Cloud API screen, and on the Developer card.

## What to build next, in order

1. **Conversations** — threads with titles, rename, delete, pin; the drawer already lists runs.
2. **Draft preservation** — the composer keeps unsent text across restarts.
3. **On-device OCR** — bundled ML Kit, ~10 MB more APK, makes Camera and Photos useful offline.
4. **Tables and citations in Markdown** — the two remaining renderers that need no backend.
5. **Backend, only if it is a product** — auth, orchestration, quotas; then search, research,
   images, memory and usage become possible.
