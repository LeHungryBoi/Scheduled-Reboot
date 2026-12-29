# Release signing and Obtainium

Release builds are signed with the shared VoltChime release key. The keystore and passwords are **not** stored in this repository; CI reads them from GitHub Actions repository secrets:

- `VOLTCHIME_KEYSTORE_BASE64` — base64-encoded keystore (`voltchime-release.jks`)
- `VOLTCHIME_STORE_PASSWORD` — keystore password
- `VOLTCHIME_KEY_PASSWORD` — key password
- Alias: `upload`
- Certificate SHA-256: `CA:12:8A:1C:74:AF:81:7A:B9:07:66:30:92:7A:FF:A4:97:F7:09:AC:75:9F:1F:D3:BA:4E:82:7A:88:68:A1:3A`

Local release builds can use the same values from `~/.gradle/gradle.properties` (`VOLTCHIME_KEYSTORE_PATH`, `VOLTCHIME_STORE_PASSWORD`, `VOLTCHIME_KEY_PASSWORD`, optional `VOLTCHIME_KEY_ALIAS`, default `upload`).

The default-branch GitHub Actions workflow decodes the keystore, builds the release and Device Owner recovery APKs, verifies the signer SHA-256 fingerprint with `apksigner`, and publishes a signed GitHub Release automatically. Version codes increase with the GitHub Actions run number.

Earlier releases used a committed public test key (`signing/scheduled-reboot-test.jks`, now removed). The certificate changed to the VoltChime key, so Android will reject an in-place update over an installation signed with that old test key unless the installer bypasses signature checks (for example a rooted device with core-patch style signature bypass). Otherwise uninstall the old build once before installing the new one; updates from the new release onward keep the same VoltChime key.
