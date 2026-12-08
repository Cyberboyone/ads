# Desktop companion (browser)

This is the simple desktop version of NELFUND Refund. It is a dependency-free browser app that reads the same school JSON configurations as the Android app, guides the student through the form, lets them choose an academic session and enter the refund amount, and prepares a print-ready request that can be saved as a PDF from the browser's print dialog. The app does not calculate or adjust amounts. Letter-style templates open a formal serif letter preview (12 pt) with the student's details, bank details, and signature block; table-style templates keep the labelled-field layout. The app does not collect attachments; attach any documents your school asks for separately when submitting.

No form values are sent anywhere or written to browser storage. Draft details exist only in page memory and are lost when the tab is closed or reloaded. The generated PDF is created by the browser's local print-to-PDF feature. This version needs no internet connection once it is opened.

## Downloadable bundle

GitHub Actions packages this browser version as the `nelfund-refund-desktop-browser-bundle` artifact. Download the artifact, unzip it, and open `index.html` directly in a modern browser. The bundle is a single self-contained file: the school templates are embedded in it, so it works offline and does not need a web server.

## Run from the repository

The source files are ES modules, so browsers require a local server when editing them. From the repository root:

```sh
python3 -m http.server 8000 --bind 127.0.0.1
```

Then open `http://127.0.0.1:8000/desktop/` in a desktop browser. The page fetches only the checked-in JSON templates from this repository; it makes no calls to external services.

To recreate the single-file downloadable bundle locally, run this from the repository root:

```sh
node desktop/build.mjs
```

It writes `desktop-bundle/index.html` plus a short `README.txt`. The bundle is a static browser page, not a native Windows/macOS/Linux installer. For a packaged offline desktop install, wrap the generated `index.html` in a trusted local webview or desktop shell without adding telemetry or network access.

## Tests

From the repository root, run `npm test --prefix desktop` (Node.js 18 or newer; no package installation is required). Tests cover manual money-entry validation and config-driven steps.
