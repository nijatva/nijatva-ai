# GitHub workflow — what belongs where

This document answers one question: how does a Nijatva app get reviewed, built and published
without putting a GitHub client inside the APK?

## 1. The decision

The developer tooling stays **outside** the app. Two reasons, one from each side of the suite:

- The suite's promise is no INTERNET in the apps that hold your data. A git client with a token in
  it would break that promise in the most dangerous way possible — a push-capable credential on a
  phone.
- A GitHub App token in an APK is a token anyone can extract. GitHub's own guidance is to keep it
  server-side.

So: the app is the product; GitHub is where the product is built. The bridge between them is CI and
pull requests, not a screen inside the app.

## 2. What is in place today

| Piece | Where | What it does |
|---|---|---|
| `scripts/check-permissions.sh` | this repo | Fails if the manifest declares anything other than `INTERNET` and `ACCESS_NETWORK_STATE`. Verified: adding `WRITE_EXTERNAL_STORAGE` exits 1. |
| `.github/workflows/build.yml` | this repo | JDK 17, publishes the signature kit from `nijatva-core`, runs the permission guard, the JVM tests, builds a debug APK, uploads it as an artifact. |

The workflow is the enforcement, not a suggestion: a pull request that widens the permissions turns
red before anyone reads it.

## 3. The safe-push sequence

Every change to this app follows the same order, which is the order the developer-workspace brief
asks for, minus the parts that need a server:

1. Read the repository and the affected files.
2. Create a branch (`feat/…`, `fix/…`). Never work on `main`.
3. Make the smallest change that does the job.
4. Run locally: `./scripts/check-permissions.sh` and `gradle test`.
5. Open a pull request. CI repeats steps 4 and 5 and builds the APK.
6. A human reads the diff. Nothing merges on a green tick alone.
7. Merge. Tag a release only when the APK has been installed and used on a phone.

What the workflow deliberately does not do: push to `main`, tag releases, or upload signing keys. A
release is a deliberate act, not a side effect of a merge.

## 4. Permission matrix for a GitHub App (when one is created)

| Permission | Level | Why |
|---|---|---|
| Metadata | Read | Repository listing, default branch |
| Contents | Read, then Write | Read to clone; write only when the App is allowed to push |
| Pull requests | Read, then Write | Read for review; write to open a PR |
| Actions | Read | CI status on the PR |
| Workflows | **None** | A workflow file is code execution; it needs its own decision |
| Administration | None (except repository creation, if you want it) | — |

The current connection in this workspace has no `CreateRepository` permission, which is why the
`nijatva-ai` repository has to be created by hand once. That is the least-privilege behaviour
working as intended.

## 5. What is not built, and why

| From the brief | Status | Reason |
|---|---|---|
| In-app repository browser | Not built | Needs INTERNET in the APK — breaks the suite's promise |
| In-app git client (clone, commit, push) | Not built | Same, plus a credential on the device |
| AI code generation inside the app | Not built | The app has no model large enough for repository-scale work; the coding assistant belongs in a desktop/CI tool |
| Diff preview and approval before push | Covered by the pull request | The PR page is the diff preview; review is the approval |
| CI results in the app | Not built | Same INTERNET objection |
| Branch protection | To do, in repository settings | Required check: `build` |

## 6. Next three steps

1. Create `vasudev-work/nijatva-ai` and push this repository (the commit is ready).
2. Turn on branch protection for `main`: require the `build` check, no direct pushes.
3. Create the GitHub App with the matrix in §4 and install it on the suite's repositories — then a
   coding agent can open pull requests without ever holding a key on a phone.
