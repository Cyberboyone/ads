# Desktop companion (browser)

This is the simple desktop version of NELFUND Refund. It is a dependency-free browser app that reads the same school JSON configurations as the Android app, guides the student through the form, lets them choose an academic session and enter the refund amount, and prepares a print-ready request that can be saved as a PDF from the browser's print dialog. The app does not calculate or adjust amounts. Attachment selection accepts any file type; only filenames are listed in the draft and files must be attached separately when submitting.

No form values are sent anywhere or written to browser storage. Draft details exist only in page memory and are lost when the tab is closed or reloaded. The generated PDF is created by the browser's local print-to-PDF feature. This version needs no internet connection once served locally.

## Run locally

From the repository root, start a static server:

```sh
python3 -m http.server 8000 --bind 127.0.0.1
```

Then open `http://127.0.0.1:8000/desktop/` in a desktop browser. The page fetches only the checked-in JSON templates from this repository; it makes no calls to external services. GitHub Actions packages this browser version as the `nelfund-refund-desktop-browser-bundle` artifact: open the successful **Desktop Companion** workflow run and download it from the Artifacts section. It is a static browser bundle, not a native Windows/macOS/Linux installer. For a packaged offline desktop install, wrap these static files in a trusted local webview or desktop shell without adding telemetry or network access.

## Tests

From this directory, run `npm test` (Node.js 18 or newer; no package installation is required). Tests cover manual money-entry validation and config-driven steps.
