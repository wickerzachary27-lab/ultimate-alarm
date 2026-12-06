# Releasing

Release AABs are built by `.github/workflows/release.yml` when a tag `vX.Y.Z` is
pushed. Signing material lives only in GitHub Actions secrets.

## One-time setup (repository owner)
1. Create an upload keystore locally (never commit it):
   ```bash
   keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Add repository secrets (Settings → Secrets and variables → Actions):
   - `RELEASE_KEYSTORE_BASE64`: output of `base64 -w0 upload.jks`
   - `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`

## Cutting a release
```bash
git tag v0.1.0
```
```bash
git push origin v0.1.0
```
The workflow runs checks, builds `app-release.aab` with R8, verifies the
signature and attaches it to a GitHub release. `versionCode` = 1000 + run number,
`versionName` = tag without the `v`.
