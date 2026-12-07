import { mkdir, readFile, rm, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const repoRoot = path.resolve(here, "..");
const outDir = path.join(repoRoot, "desktop-bundle");

const schoolFiles = ["ui.json", "atbu.json", "fuk.json", "other.json"];

const [html, css, logic, app] = await Promise.all([
  readFile(path.join(here, "index.html"), "utf8"),
  readFile(path.join(here, "styles.css"), "utf8"),
  readFile(path.join(here, "logic.js"), "utf8"),
  readFile(path.join(here, "app.js"), "utf8"),
]);

const schools = [];
for (const file of schoolFiles) {
  const text = await readFile(path.join(repoRoot, "app/src/main/assets/schools", file), "utf8");
  schools.push(JSON.parse(text));
}

// The source files are ES modules so the Node tests can import them. The
// downloadable bundle is a single classic script (opened straight from disk,
// where ES modules are blocked by the browser's file:// origin rules).
const logicClassic = logic.replace(/^export\s+/gm, "");
const appClassic = app.replace(/^import[^\n]*\n/m, "");
if (logicClassic === logic) throw new Error("Could not strip the exports from desktop/logic.js");
if (appClassic === app) throw new Error("Could not strip the import from desktop/app.js");

const inlineData = `window.__NELFUND_SCHOOLS__ = ${JSON.stringify(schools).replace(/</g, "\\u003c")};`;

const scriptTag = /[ \t]*<script type="module" src="\.\/app\.js"><\/script>\s*/;
if (!scriptTag.test(html)) throw new Error("desktop/index.html no longer contains the app.js module script tag");
if (!html.includes('<link rel="stylesheet" href="./styles.css" />')) {
  throw new Error("desktop/index.html no longer links ./styles.css");
}

let bundle = html
  .replace('<link rel="stylesheet" href="./styles.css" />', () => `<style>\n${css}\n    </style>`)
  .replace(scriptTag, "")
  .replace("script-src 'self'", "script-src 'self' 'unsafe-inline'")
  .replace("style-src 'self'", "style-src 'self' 'unsafe-inline'");

const inlineScript = `    <script>\n${logicClassic}\n${inlineData}\n${appClassic}\n    </script>\n`;
if (!bundle.includes("</body>")) throw new Error("desktop/index.html is missing a closing body tag");
bundle = bundle.replace("</body>", () => `${inlineScript}  </body>`);

await rm(outDir, { recursive: true, force: true });
await mkdir(outDir, { recursive: true });
await writeFile(path.join(outDir, "index.html"), bundle, "utf8");
await writeFile(
  path.join(outDir, "README.txt"),
  [
    "NELFUND Refund desktop companion",
    "================================",
    "",
    "Open index.html in a modern browser. It is a single self-contained file:",
    "the school templates are embedded, so it works offline and can be opened",
    "straight from this folder (no web server needed).",
    "",
    "No student information is sent anywhere. Draft details stay in the browser",
    "tab and disappear when it is closed. Use the browser's Print dialog to save",
    "the request as a PDF, then submit it yourself through your school's channel.",
    "",
    "This is an unofficial helper. It is not connected to NELFUND or any university.",
    "",
  ].join("\n"),
  "utf8",
);

console.log(`Built ${path.relative(repoRoot, path.join(outDir, "index.html"))} (${bundle.length} bytes)`);
