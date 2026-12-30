# Fitness Android releases

Use the original Fitness certificate for every update. Never generate a new key without explicit owner approval. Keep both private folders outside Git. Share only the verified APK.

## Signing and recovery

- Primary folder is `%LOCALAPPDATA%\FitnessRelease`.
- Backup folder is `%USERPROFILE%\FitnessSigningBackup` on the same drive.
- Each contains `fitness.p12` (PKCS12, alias `fitness`) and `password.dpapi` protected by the owner's Windows login. Only the certificate fingerprint is public. It is pinned in Sign-Fitness.ps1.
- If the primary folder is lost, sign in with the original Windows account on this PC. Preserve any damaged files separately. Recreate the primary folder with access restricted to the owner. Copy both backup files into it and run the release procedure below. Stop if Windows cannot decrypt the password or certificate verification fails.
- These copies protect against file loss, not loss of the drive or Windows account. Before replacing Windows or moving computers, save the keystore on encrypted offline storage and securely transfer its password to an independent password manager from the original login. Verify recovery before retiring the old PC. Never paste credentials into chat, shell arguments, logs or Git.

## Release procedure

Use PowerShell 7 under the owner login with JDK 21 and ANDROID_HOME pointing to the Android SDK. For updates increase versionCode and versionName first. From android run one Gradle invocation at a time.

```powershell
.\gradlew.bat --offline :app:assembleRelease :app:testReleaseUnitTest
if ($LASTEXITCODE -ne 0) { throw 'Release checks failed' }
.\Sign-Fitness.ps1
```

The script verifies the signature, expected certificate and alignment before copying to the project release folder. Never distribute the unsigned Gradle output. Verify the final APK hash and package. Test on a compatible device with no conflicting installation. The owner's debug installation must remain untouched.
