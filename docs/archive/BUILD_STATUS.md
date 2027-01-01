# SmartStore 10.1.4 — Build and verification status

## Release candidate
- Baseline received: `SmartStore-v10.1.3.zip`.
- Candidate version: `10.1.4` (`versionCode=100104`).
- `applicationId` remains `com.smartstore.app`.
- Permanent signing configuration and GitHub secret names are unchanged.

## Changes in 10.1.4
- Updated Android version metadata, in-app version labels and license User-Agent to `10.1.4`.
- Removed the misleading dead-code message suggesting a Debug-key fallback; Gradle fails before build configuration if the permanent keystore is missing.
- Added source-sale identifiers to newly created split-database return rows.
- Enforced cumulative returned-quantity limits against the original sale line in both legacy and split repositories.
- Prevented cancellation of a sale line after a prior partial return when safe reversal cannot be established in both repositories.
- Prevented full invoice cancellation after a return row exists, avoiding duplicate stock and money reversals.
- Updated README and release documentation to the same version.

## Verification completed in this environment
- ZIP archive extracted successfully; source tree inspected.
- Android `applicationId` and permanent-signing configuration were preserved.
- Static scan confirms no remaining active-source references to version `10.1.3` or old version code `100103`.
- All 12 Android XML resource files parse successfully; Arabic and French each contain all 397 base string resource keys after filling 14 missing French import-center translations.
- PHP syntax checks passed for both admin-dashboard endpoints. A Kotlin parser-style pass found no syntax diagnostics in the changed Kotlin files, but semantic compilation was blocked by missing Android/Room dependencies.
- No Android SDK, Gradle executable or Gradle Wrapper JAR is available in this environment. JDK 21 is present, but the project workflow uses JDK 17.
- Therefore Kotlin/Room compilation, Gradle unit tests, APK assembly, APK signature verification and Android device tests have NOT been run here.

## Release gate — required before installing over the current app
1. Confirm the four existing GitHub secrets are present: `SMARTSTORE_KEYSTORE_BASE64`, `SMARTSTORE_STORE_PASSWORD`, `SMARTSTORE_KEY_ALIAS`, `SMARTSTORE_KEY_PASSWORD`.
2. Run GitHub Actions `Build APK` and require all unit tests and both APK builds to pass.
3. Verify the Release APK signature and confirm it is signed by the same permanent certificate as the installed production app.
4. Install over a backup/test copy of the current app; do not uninstall the production app to test an update.
5. Test sale, partial return, repeated return rejection, sale cancellation, invoice cancellation after return rejection, debts, cash ledger, purchases, financial-year switching/closing, backup/restore and archived-year read-only behavior using copied data.
6. Do not install on the live store device or use live store data until the above checks pass.

## Known limitations and operational warning
- The split-database partial-return guard is intentionally conservative. A full invoice cancellation is blocked if a return exists because historical return rows may not identify the original sale line reliably. Resolve the return first; do not manually delete ledger rows.
- New installations currently receive known starter PINs from the existing onboarding path (`000000`, `111111`, `222222`). This behavior was not silently changed because it could lock out users or alter onboarding. Change the administrator PIN immediately after first login and replace/remove unused starter accounts before production use.
- The permanent keystore itself is not included in the ZIP. Its identity cannot be verified without comparing the Release APK certificate fingerprint with the already-installed app's certificate.
- Backup/restore crash-recovery and all financial paths still require execution on Android with a copied dataset.
