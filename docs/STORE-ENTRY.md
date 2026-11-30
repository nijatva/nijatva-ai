# Getting Nijatva AI into the suite index

The index lives in `nijatva/nijatva-suite` as `index-v1.json`, built by `tools/generate_index.py`
from GitHub Releases. Two of its rules decide when this app can appear, and one of them is why OCR
cannot use ML Kit.

## What the index enforces

From `tools/index-policy.json` and `INDEX-SETUP.md`:

- **A debug build is refused** (`application-debuggable`). Every APK produced so far is debug.
- **Any APK whose dex contains `com/google/android/gms` is refused** — Play Services, byte-scanned
  in `classes*.dex`. This is the rule that rules out ML Kit: `com.google.mlkit:text-recognition`
  depends on `play-services-base` and `play-services-basement`, so OCR through ML Kit would make the
  app unindexable.
- Target SDK must be 34 or higher (this app is 35).
- A signing certificate is recorded per app; a later build must be signed with the same one.
- A version code may not go backwards.

## What the entry looks like

```json
{
  "categories": [],
  "issueTracker": "https://github.com/nijatva/nijatva-ai/issues",
  "license": "Apache-2.0",
  "localized": {
    "en-US": {
      "description": "A text assistant with three engines: built-in rules, a downloaded on-device model, or your own OpenAI-compatible key.",
      "name": "Nijatva AI",
      "summary": "Ask, summarise, rewrite, shorten, draft and list actions, with the conversation kept on the phone."
    }
  },
  "name": "Nijatva AI",
  "packageName": "com.nijatva.ai",
  "sourceCode": "https://github.com/nijatva/nijatva-ai",
  "suggestedVersionCode": 29,
  "suggestedVersionName": "0.21.0",
  "summary": "Ask, summarise, rewrite, shorten, draft and list actions, with the conversation kept on the phone."
}
```

`license` says Apache-2.0, which is what the other entries say. **This repository has no LICENSE
file yet** — add one before the entry goes in, or the claim is wrong.

## What has to happen first

1. **A release build.** `assembleRelease` with a keystore, `isMinifyEnabled` decided, and the APK
   attached to a GitHub Release. Debug is refused by the policy.
2. **A LICENSE file** in this repository.
3. **The certificate recorded** in the suite, so the next release is checked against it.

Until those three exist, the entry above is prepared, not applicable.
