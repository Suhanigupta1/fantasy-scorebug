# Releasing

Releases are built by GitHub Actions when a version tag is pushed. Each release attaches a signed APK.

## One-time setup: a signing key

Android only upgrades an app in place when every version is signed with the **same key**, so create one key and keep it forever (and back it up somewhere safe).

```bash
keytool -genkeypair -v -keystore scorebug-release.jks -alias scorebug \
  -keyalg RSA -keysize 4096 -validity 10000
```

Never commit the keystore. `.gitignore` already excludes `*.jks` and `*.keystore`.

Add these **repository secrets** (Settings → Secrets and variables → Actions):

| Secret | Value |
|---|---|
| `SCOREBUG_KEYSTORE_BASE64` | `base64 -w0 scorebug-release.jks` (macOS: `base64 -i scorebug-release.jks`; Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("scorebug-release.jks"))`) |
| `SCOREBUG_KEYSTORE_PASSWORD` | the keystore password |
| `SCOREBUG_KEY_ALIAS` | `scorebug` (or the alias you chose) |
| `SCOREBUG_KEY_PASSWORD` | the key password |

Without these secrets the release workflow fails instead of publishing an unsigned or randomly-signed APK.

## Cutting a release

1. Bump `versionCode` (+1) and `versionName` in `app/build.gradle`.
2. Move the **Unreleased** notes in `CHANGELOG.md` under the new version and date.
3. Commit, then tag and push:

   ```bash
   git tag v0.5.0
   git push origin main --tags
   ```

4. The **Release** workflow runs the tests, builds `fantasy-scorebug-v0.5.0.apk`, and publishes a GitHub release with the changelog section as notes.

## Building a signed APK locally

```bash
export SCOREBUG_KEYSTORE_FILE=/path/to/scorebug-release.jks
export SCOREBUG_KEYSTORE_PASSWORD=...
export SCOREBUG_KEY_ALIAS=scorebug
export SCOREBUG_KEY_PASSWORD=...
./gradlew assembleRelease
# → app/build/outputs/apk/release/app-release.apk
```
