# Release checklist

A release must not be tagged or published until the Android CI unit, lint, debug-build, and emulator instrumentation checks pass. School owners must also resolve the open verification items listed below; until then, treat builds as test builds only.

## Signing setup

Keep the signing keystore outside the repository and never commit it. Set these environment variables in the build environment:

- `NELFUND_RELEASE_STORE_FILE`: absolute path to the keystore
- `NELFUND_RELEASE_STORE_PASSWORD`
- `NELFUND_RELEASE_KEY_ALIAS`
- `NELFUND_RELEASE_KEY_PASSWORD`

Then build the signed APK with `./gradlew assembleRelease`. The app Gradle file reads signing values only from the environment. Do not put them in `local.properties`, source files, or CI logs.

## Test-build distribution

1. Resolve school form, addressee, and required-field questions with each bursary. Students enter refund amounts themselves; the apps must not calculate or adjust them.
2. Run `./gradlew test lint assembleDebug` and `./gradlew connectedDebugAndroidTest` on an API 36 emulator. Review the output APK and the privacy manifest (no network permission, backup disabled).
3. For the requested initial **test build**, create the tag `v0.1.0` only after checks pass, then attach `app/build/outputs/apk/debug/app-debug.apk` to a GitHub release. Clearly label it as a test build, not an official or signed production release.
4. Never attach a keystore or release-signed APK to the test-build release.

## Open owner decisions

- Confirm each school's required fields and any documents the bursary expects. Students enter the refund amount themselves; do not add automatic calculations.
- Obtain ATBU's official sample and UI's exact form fields.
- Confirm FUK's official wording and the documents its bursary expects with the letter.
- Confirm the appropriate addressee and fields for the generic “Other university” template.
- Choose the final app icon and display name.
