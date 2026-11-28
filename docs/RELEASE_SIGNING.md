# Release signing and Obtainium

Android updates require the same signing certificate as the installed app. Changing the key means the next APK cannot update the existing installation in place.

Generate a key on a trusted local machine and back up the original keystore securely. Do not commit the key or its passwords.

```bash
keytool -genkeypair -v -keystore scheduled-reboot-release.jks -alias scheduled-reboot -keyalg RSA -keysize 4096 -validity 10000
base64 -w 0 scheduled-reboot-release.jks
```

Add these repository Actions secrets:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

The workflow uploads debug APKs as build artifacts. It publishes a GitHub Release only after all four signing secrets are configured. Release APKs use monotonically increasing version codes and version names based on the Actions run number.

Use the repository's Releases page as the Obtainium source. Keep the keystore and passwords backed up; never rotate the key casually.
