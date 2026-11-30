# Cutting a release

The store index refuses debug builds, so a published APK has to be a signed release. Signing
material never goes into the repository; it lives in `keystore.properties` locally (gitignored) and
in four repository secrets in CI.

## One time: create the suite keystore

```powershell
keytool -genkeypair -v -keystore nijatva-release.jks -alias nijatva `
  -keyalg RSA -keysize 4096 -validity 10000 `
  -dname "CN=Nijatva, O=Nijatva, C=IN"
```

Keep `nijatva-release.jks` somewhere safe and backed up. **If it is lost, every future update is a
new app**: Android refuses to install a build signed with a different key over an existing one, and
the store index records the certificate per app.

## One time: point the build at it

Create `keystore.properties` in the repository root:

```properties
storeFile=C:/keys/nijatva-release.jks
storePassword=…
keyAlias=nijatva
keyPassword=…
```

`app/build.gradle.kts` reads it, and only then configures the release signing. Without the file the
release build is unsigned, which is deliberate: a build that silently falls back to the debug key
would look fine and be wrong.

## One time: the CI secrets

Base64 the keystore and add four secrets under Settings → Secrets and variables → Actions:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\keys\nijatva-release.jks")) | Set-Clipboard
```

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | the clipboard contents |
| `KEYSTORE_PASSWORD` | store password |
| `KEY_ALIAS` | `nijatva` |
| `KEY_PASSWORD` | key password |

## Every release

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`, and the label in
   `SettingsActivity` — they must agree with what the app shows.
2. Commit, then tag and push:

```powershell
git commit -am "Nijatva AI 0.22.0"
git tag v0.22.0
git push
git push origin v0.22.0
```

3. The `release` workflow builds, tests, signs, refuses a debuggable APK, and attaches the APK to a
   GitHub Release named after the tag.
4. Check the release page: the APK must be the one the workflow built, not an upload from a laptop.

## Before the first release, still open

- **Minification stays off.** `isMinifyEnabled = false` until a release build has been run on a
  phone; a shrunken build nobody tested is a worse trade than a larger APK.
- **Lint does not fail the build.** `abortOnError = false`. Turning it on is the next quality step,
  but it will surface work first.
- **The certificate has to be recorded in the suite** before the index will accept the second
  release.

## The guard that used to be a plugin

The suite's `no-gms-check` plugin and `nijatva-guard` were removed. The rule they enforced is not:
`scripts/check-no-gms.sh` scans the built APK's dex for Play Services, Firebase, Play Core, ads,
Crashlytics, Amplitude and Facebook Ads — the same list as the store's `index-policy.json` — and
fails the build. Both workflows run it, so an APK that would be refused at publish time is stopped
earlier, where the diff is small.

It is a mirror of the policy, not a copy of it: if `index-policy.json` changes, this list has to
change with it.
