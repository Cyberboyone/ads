# NELFUND Refund

NELFUND Refund is an unofficial Android app and simple desktop browser companion for Nigerian university students to prepare a school-fee refund request and export it as a PDF. The app does not submit requests and does not contact NELFUND, a university, or any server. Students submit any prepared PDF themselves through their school's own channel.

Student and bank details are stored locally in Room. Exported PDFs stay in app-private storage until they are shared through Android's share sheet or saved to a location the student picks with the system file picker. Android backup is disabled, and the app requests no network permission. This project is not affiliated with NELFUND, the Federal Government of Nigeria, or any university. Generated requests are not official documents and are not evidence that a request was submitted or approved.

## Included school configurations

- University of Ibadan (UI)
- Abubakar Tafawa Balewa University (ATBU)
- Federal University Kashere (FUK)
- Other university — a general, editable letter template with no assumed school-specific requirements

The named-school configurations are marked partial. The general template is marked as needing a school template. Their notes preserve source limitations and unresolved requirements; verify details with the relevant bursary before use. Students choose an academic session and enter their own refund amount. Neither app calculates or adjusts amounts, and each template has a single amount field, labelled as the school fees paid by the student.

Letter-style templates (FUK and Other) render as a formal 12 pt serif letter: the student's own details, date, addressee, salutation, request body, bank details, and signature block. `{{field_id}}` placeholders in `through` lines are filled from the form and dropped when the referenced value is empty. The app bundles Liberation Serif under the SIL Open Font License (`app/src/main/assets/fonts/`) because Times New Roman is not available on Android. Table-style templates (UI and ATBU) keep the labelled-field layout. Attachments are not collected by either app; students should attach any documents the bursary asks for when they submit the PDF.

## Build and test

Open this project in Android Studio with JDK 17 and Android SDK 36 installed, or run:

```sh
./gradlew test lint assembleDebug
./gradlew connectedDebugAndroidTest
```

The first command runs JVM unit tests, lint, and the debug APK build. The second runs the Compose request-flow, Room in-memory, and PDF renderer instrumentation tests on an Android emulator.

## Desktop companion

A simple, browser-based desktop companion lives in `desktop/`. Run `npm test --prefix desktop` for its logic tests. The `Desktop Companion` GitHub Actions workflow packages a downloadable ZIP artifact containing the static app and school configs; it is not a native Windows/macOS/Linux executable. See [desktop/README.md](desktop/README.md) for local use.
