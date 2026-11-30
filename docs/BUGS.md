# Bugs found in Nijatva AI 0.18.0

A read-through of every screen's logic, not a test run. Each entry says what was wrong, what the
user would see, and what changed. Fixed in **0.18.1**.

## Fixed

| # | Bug | What a user saw | Fix |
|---|---|---|---|
| 1 | **Stop did not stop.** The worker thread kept delivering deltas and a final `onDone` after `cancel()`. | The answer kept growing after Stop, and then the whole reply was saved anyway. | Every run takes a token; a callback whose token is stale is dropped. `stop()` bumps the token before cancelling. |
| 2 | A run that finished after the user opened another thread was saved into **that** thread. | An answer appearing in the wrong conversation. | The thread id is captured when the run starts and used when it finishes. |
| 3 | A stopped answer was shown but never saved. | The text was on screen, missing from Library and History. | The partial answer is saved on stop, with Star and Move available like any other. |
| 4 | History showed raw keys. | Rows read `summarise`, `reply`, `chat` instead of Summarise, Reply, Ask. | One `modeLabel()` mapping, same as the Library. |
| 5 | Run ids were `"r" + millis`. | Two runs in the same millisecond shared an id, so starring one starred both. | Ids carry a random suffix as well. |
| 6 | Discover's search raced itself: an older response could overwrite a newer one. | Typing quickly showed results for a query you had already changed. | A search token; only the newest result paints. |
| 7 | Image runs dropped the conversation. | "What is this?" with a photo had no idea what "this" followed. | The image path now carries the same history as the text path. |
| 8 | Markdown was re-parsed on every token. | Long answers made the UI stutter while streaming. | Re-render only when 24+ new characters have arrived; the final render is always exact. |
| 9 | Two `Discover` class files existed after a bad rename. | Build failure, not a user bug. | Removed; the activity lives in `DiscoverActivity.java`. |

## Known, not fixed (and why)

| # | Issue | Why it is still there |
|---|---|---|
| A | `ModelsActivity` has a single `verifying` flag. Two downloads finishing in the same second would verify only one. | The screen starts one download at a time, so it cannot happen through the UI today. Fix when multi-select download arrives. |
| B | After a failed model download, the DownloadManager id stays set until the next attempt. | The card already offers Download again; the stale id is only used for the "failed" label. |
| C | Discover fires a request per keystroke (the token only fixes ordering). | Debouncing is a nicety; Hugging Face rate-limits, and the search field is not used in bursts. |
| D | A saved draft is restored into a **new** thread, not the one it came from. | Restoring the thread too would need the thread id in the draft record; small, but changes the draft format. |
| E | `Markdown.inline` leaves a third unmatched `**` on screen. | Cosmetic; a proper inline parser is a bigger job than a bug fix. |
| F | `ChatActivity` keeps a `running` field; if the process is killed mid-answer nothing is saved. | That is correct behaviour — a half-written answer is not worth restoring as if it were complete. |

## How these were found

Reading the call paths, not running the app: `send()` → `startRun()` → listener callbacks →
`finishRun()` / `failRun()` / `stop()`, then the store writes, then each screen's `render()`. The
two that mattered most (1 and 2) both come from the same mistake: the screen assumed a run either
finishes or is cancelled, and never both.
