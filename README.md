# NELFUND Refund

NELFUND Refund is an unofficial Android app and simple desktop browser companion for Nigerian university students to prepare a school-fee refund request and export it as a PDF. The app does not submit requests and does not contact NELFUND, a university, or any server. Students submit any prepared PDF themselves through their school's own channel.

Student and bank details are stored locally in Room. Exported PDFs stay in app-private storage until shared through Android's share sheet. Android backup is disabled, and the app requests no network permission. This project is not affiliated with NELFUND, the Federal Government of Nigeria, or any university. Generated requests are not official documents and are not evidence that a request was submitted or approved.

## Included school configurations

- University of Ibadan (UI)
- Abubakar Tafawa Balewa University (ATBU)
- Federal University Kashere (FUK)
- Other university — a general, editable letter template with no assumed school-specific requirements

The named-school configurations are marked partial. The general template is marked as needing a school template. Their notes preserve source limitations and unresolved requirements; verify details with the relevant bursary before use. Students choose an academic session and enter their own refund amount. Neither app calculates or adjusts amounts. Attachment selection is unrestricted by file type; selected attachment names appear in the draft, while the files must be submitted separately through the school's channel.

## Build and test

Open this project in Android Studio with JDK 17 and Android SDK 36 installed, or run:

```sh
./gradlew test lint assembleDebug
./gradlew connectedDebugAndroidTest
```

The first command runs JVM unit tests, lint, and the debug APK build. The second runs the Compose request-flow, Room in-memory, and PDF renderer instrumentation tests on an Android emulator.

## Desktop companion

A simple, browser-based desktop companion lives in `desktop/`. Run `npm test --prefix desktop` for its logic tests. The `Desktop Companion` GitHub Actions workflow packages a downloadable ZIP artifact containing the static app and school configs; it is not a native Windows/macOS/Linux executable. See [desktop/README.md](desktop/README.md) for local use.
