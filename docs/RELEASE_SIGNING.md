# Release signing and Obtainium

This repository currently uses a **public, disposable test signing key** so releases can be installed through Obtainium without configuring GitHub Actions secrets.

- Keystore: `signing/scheduled-reboot-test.jks`
- Alias: `scheduled-reboot-test`
- Store/key password: `scheduled-reboot-test`
- Certificate SHA-256: `AD:93:A6:8D:CF:5E:95:A3:62:3A:30:85:B4:3E:18:35:CF:DC:0E:D6:EC:62:6B:C9:C9:1E:FD:01:1B:D1:32:7F`

The private key is intentionally committed to this public repository. Anyone can extract it and sign an APK that appears to come from this test build. Do not use this signing identity for an app that protects sensitive data or for a production Play Store release.

**Important:** Keep this exact keystore unchanged. Android requires updates to use the same signing certificate. If the key is replaced, Obtainium cannot update the existing installation; uninstalling and reinstalling will be required.

The default-branch GitHub Actions workflow builds and publishes a signed APK release automatically. Version codes increase with the GitHub Actions run number.

For a future production release, replace this arrangement with a private keystore and GitHub Actions secrets before distributing a production app.
