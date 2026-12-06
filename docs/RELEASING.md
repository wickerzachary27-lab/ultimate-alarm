# Releasing

Release AABs are built by [`.github/workflows/release.yml`](../.github/workflows/release.yml)
when a tag matching `v*` (use `vX.Y.Z`) is pushed (R-603). Signing material lives
**only** in GitHub Actions secrets (R-006): the repository is public, and no
keystore, password or `keystore.properties` is ever committed.

How the pieces fit together:

| Secret | Used by | What it is |
|--------|---------|------------|
| `RELEASE_KEYSTORE_BASE64` | "Decode keystore from secrets" step | The upload keystore file, base64-encoded. The workflow decodes it to `$RUNNER_TEMP/release.jks` and exports `RELEASE_STORE_FILE`. The job fails early with an error pointing here if it is missing. |
| `RELEASE_STORE_PASSWORD` | `app/build.gradle.kts` → `signingConfigs.release.storePassword` | Keystore password. |
| `RELEASE_KEY_ALIAS` | `signingConfigs.release.keyAlias` | Alias of the key inside the keystore (this guide uses `upload`). |
| `RELEASE_KEY_PASSWORD` | `signingConfigs.release.keyPassword` | Password of that key. |

`app/build.gradle.kts` only creates the `release` signing config when the
`RELEASE_STORE_FILE` environment variable is set, so local `bundleRelease`
builds without it are unsigned, and nothing secret is read from files in the repo.

`.gitignore` already excludes `*.jks`, `*.keystore`, `keystore.properties`,
`signing/` and `/release/`. Treat that as a safety net, not permission: keep the
keystore **outside** the repository folder anyway.

---

## 1. One-time setup (repository owner)

### 1.1 Create the upload keystore
Run this in a private folder outside any git checkout, e.g. `~/keys/ultimate-alarm/`:

```bash
mkdir -p ~/keys/ultimate-alarm && chmod 700 ~/keys/ultimate-alarm
```
```bash
cd ~/keys/ultimate-alarm
```
```bash
keytool -genkeypair -v -keystore upload.jks -storetype PKCS12 -alias upload -keyalg RSA -keysize 4096 -validity 10000
```

- `-validity 10000` days (~27 years). Google Play requires the key to be valid
  until at least 22 October 2033; 10000 days covers that comfortably.
- `-alias upload` — whatever you choose becomes the `RELEASE_KEY_ALIAS` secret.
- `keytool` asks for a keystore password and your name/organisation. With
  PKCS12 the key password is the same as the store password, so
  `RELEASE_KEY_PASSWORD` = `RELEASE_STORE_PASSWORD`.
- Use a long random password from a password manager.

Check it:
```bash
keytool -list -v -keystore upload.jks -alias upload
```
Note the **SHA-256 certificate fingerprint**; you will compare it later.

### 1.2 Back it up
Losing the upload key is recoverable with Play App Signing (see §5) but slow;
leaking it is worse. Do both of these:
- Store `upload.jks` **and** its password in your password manager (most accept
  file attachments), or on an encrypted USB stick kept offline.
- Keep a second encrypted copy somewhere physically separate.
- Never e-mail it, put it in a chat, a cloud folder that syncs into a repo, or
  inside this repository.

### 1.3 Base64-encode it
Linux (GNU coreutils):
```bash
base64 -w0 upload.jks > upload.jks.b64
```
macOS:
```bash
base64 -i upload.jks -o upload.jks.b64
```
The output must be a single line. Delete `upload.jks.b64` after you have added
the secret (§1.4) — it is the keystore in another encoding.

### 1.4 Add the four GitHub secrets
**Web UI:** repository → **Settings → Secrets and variables → Actions → New
repository secret**. Add, with exactly these names:
`RELEASE_KEYSTORE_BASE64` (paste the contents of `upload.jks.b64`),
`RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` (`upload`), `RELEASE_KEY_PASSWORD`.

**GitHub CLI** (run from inside your clone so `gh` picks the right repo; each
command reads the value from stdin/prompt, so it does not land in shell history):
```bash
gh secret set RELEASE_KEYSTORE_BASE64 < ~/keys/ultimate-alarm/upload.jks.b64
```
```bash
gh secret set RELEASE_STORE_PASSWORD
```
```bash
gh secret set RELEASE_KEY_ALIAS --body upload
```
```bash
gh secret set RELEASE_KEY_PASSWORD
```
```bash
gh secret list
```
`gh secret list` should show all four names (values are never shown).
```bash
rm ~/keys/ultimate-alarm/upload.jks.b64
```

---

## 2. Versioning
Nothing to bump by hand. `app/build.gradle.kts` reads `VERSION_CODE` and
`VERSION_NAME` from the environment (local default `1` / `1.0.0`), and the
workflow sets them:
- `versionName` = tag without the leading `v` (`v1.0.0` → `1.0.0`).
- `versionCode` = `1000 + GITHUB_RUN_NUMBER` (always increases between runs).

Consequences:
- Re-running a failed job reuses the same run number, hence the same
  `versionCode`. If that AAB was already uploaded to Play, Play rejects it as a
  duplicate: fix forward and push a new tag (e.g. `v1.0.1`) instead.
- A manual **Run workflow** (`workflow_dispatch`) builds `0.0.0-dev` and does
  not create a GitHub release; use it as a dry run. With the four secrets set it
  signs with the upload key. Without them it still runs every step, but signs
  with the debug key and uploads the artifact as
  `app-release-aab-debug-signed-dry-run`. That bundle proves the pipeline (tests,
  R8, bundling, signature check) and must never be uploaded to Play. A tag build
  without the secrets still fails at the keystore step.
- A pull request that changes the release workflow, `app/build.gradle.kts`,
  `app/proguard-rules.pro` or the version catalog runs the same job as a
  debug-signed dry run, even when the secrets are set, so a broken release
  pipeline shows up before the tag.

## 3. Cut the release
Make sure `main` is green in CI and `docs/ROADMAP.md` is current, then:
```bash
git checkout main
```
```bash
git pull --ff-only
```
```bash
git tag -a v1.0.0 -m "Ultimate Alarm 1.0.0"
```
```bash
git push origin v1.0.0
```

Watch it: repository → **Actions → Release**, or
```bash
gh run watch "$(gh run list --workflow=release.yml --limit 1 --json databaseId --jq '.[0].databaseId')"
```
The job (timeout 45 min) runs, in order: decode keystore → version from tag →
`ktlintCheck detekt :domain:test :domain:koverVerify :app:testDebugUnitTest
:app:verifyReleaseNoNetworkPermission` → `:app:bundleRelease` (R8 + shrink) →
`jarsigner -verify` → uploads artifact `app-release-aab` (AAB + `mapping.txt`)
→ attaches `app-release.aab` to a GitHub release named after the tag with
auto-generated notes.

Common failures:
- `RELEASE_KEYSTORE_BASE64 secret is not set` → §1.4.
- `Keystore was tampered with, or password was incorrect` / `Cannot recover key`
  → wrong `RELEASE_STORE_PASSWORD` / `RELEASE_KEY_PASSWORD`, or the
  `RELEASE_KEYSTORE_BASE64` value is truncated or not the keystore (re-encode with
  §1.3 and paste the whole file; `base64 --decode` ignores line breaks, so wrapping
  alone is not the cause).
- `No key with alias ... found` → `RELEASE_KEY_ALIAS` does not match `keytool -list`.

## 4. Download and verify the signed AAB
```bash
gh release download v1.0.0 --pattern app-release.aab --dir /tmp/ua-1.0.0
```
(or download the `app-release-aab` artifact from the run page, which also holds
`mapping.txt` — keep that for de-obfuscating crash traces from Play.)

```bash
jarsigner -verify -verbose -certs /tmp/ua-1.0.0/app-release.aab
```
Expected: `jar verified.` and a certificate whose subject is the name you gave
`keytool`. To compare fingerprints with §1.1:
```bash
keytool -printcert -jarfile /tmp/ua-1.0.0/app-release.aab
```
The SHA-256 must equal the one from `keytool -list`. Warnings about the
certificate being self-signed or having no timestamp are normal for upload keys.

Optional, with [bundletool](https://github.com/google/bundletool/releases) —
build a universal APK signed with the same key and install it on a test phone:
```bash
bundletool build-apks --bundle=/tmp/ua-1.0.0/app-release.aab --output=/tmp/ua-1.0.0/app.apks --mode=universal --ks=$HOME/keys/ultimate-alarm/upload.jks --ks-key-alias=upload
```
```bash
bundletool install-apks --apks=/tmp/ua-1.0.0/app.apks
```
Then run **Test my alarm (rings in 10 s)** on the device (R-504) to smoke-test
the R8 build. Note this APK is signed with your upload key, not Play's app
signing key, so it cannot update a Play-installed copy.

## 5. Google Play App Signing
Use Play App Signing (default for new apps): Google holds the **app signing
key**; the keystore above is only your **upload key**. When creating the app in
Play Console, let Google generate the app signing key, then upload
`app-release.aab`; Play records the upload certificate from it. Play Console →
*Test and release → App integrity* shows both certificates — the upload
certificate SHA-256 must match §1.1. Play policy notes: [PLAY_POLICY.md](PLAY_POLICY.md).

## 6. If the upload key or a secret leaks
1. **Contain:** delete the four secrets (or at least `RELEASE_KEYSTORE_BASE64`)
   in Settings → Secrets and variables → Actions so no new builds sign with it.
   If it was committed, treat it as public forever — removing it from history
   does not un-leak it (forks and caches keep copies).
2. **Reset the upload key:** generate a new keystore (§1.1), export its
   certificate with
   `keytool -export -rfc -keystore upload-new.jks -alias upload -file upload_certificate.pem`,
   and in Play Console → *App integrity → Upload key* request an upload key
   reset, attaching `upload_certificate.pem`. Google processes it (typically a
   few days); until then you cannot publish.
3. **Re-arm CI:** after Google confirms, set the four secrets for the new key
   (§1.3–1.4), securely delete the old keystore and any copies, and cut a new
   tag.
4. Because Play holds the app signing key, users' installs are unaffected: an
   APK signed with the leaked upload key cannot update a Play-installed copy,
   and after the reset Play no longer accepts uploads signed with it.
5. A leaked **password** alone (without the file) still warrants rotation:
   create a new keystore and follow steps 2–3.
6. Record the incident and the new upload-certificate fingerprint in
   `docs/DECISIONS.md`.
