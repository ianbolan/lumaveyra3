# LUMAVEYRA Android upgrade signing

Android only permits an APK to update an installed app when the package/application ID
and signing certificate match. Keep `applicationId = "com.lumaveyra.app"` unchanged
and increase `versionCode` for every release.

## One-time setup for persistent release signing

Create one private Android upload/release keystore on a trusted computer:

```bash
keytool -genkeypair -v -keystore lumaveyra-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias lumaveyra
base64 -w 0 lumaveyra-release.jks
```

Keep the keystore and passwords backed up securely. Never commit the keystore or
passwords to this repository. In GitHub, open Settings -> Secrets and variables ->
Actions -> New repository secret and add these four secrets:

- `LUMAVEYRA_KEYSTORE_BASE64`: the complete output of the base64 command
- `LUMAVEYRA_STORE_PASSWORD`: the keystore password
- `LUMAVEYRA_KEY_ALIAS`: `lumaveyra` (or the alias chosen above)
- `LUMAVEYRA_KEY_PASSWORD`: the key password

After all four secrets exist, GitHub Actions automatically builds and uploads
`lumaveyra-release-apk`, signed with the persistent identity. Install that signed
APK once; later APKs signed with the same key can be installed over it, preserving
the app's private data and settings.

Until these secrets are configured, Actions deliberately creates a temporary debug
APK. Debug APKs from separate hosted runners may have different signing certificates
and should not be treated as upgradeable release packages.

## Every future version

- Keep `applicationId` exactly `com.lumaveyra.app`.
- Never replace or regenerate the release keystore.
- Increase `versionCode` for every published APK; update `versionName` for display.
- Distribute the signed release APK, not the temporary debug APK.

The user can then download a new signed APK and tap **Update** in Android's installer;
uninstalling first should not be necessary. This workflow does not yet implement
silent/background in-app updates; Android will still ask the user to approve an update.
