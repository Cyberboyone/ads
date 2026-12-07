/* Progressive enhancements shared by the desktop and phone browser app. */
const FUK_ID = "fuk";
const LETTER_BODY = `I am writing to respectfully request your review of the school fees I paid for the academic session stated above. I am a student of Federal University Kashere in the faculty and department listed in this letter. The amount entered in this draft is the amount I report having paid. I can provide receipts or other supporting records if they are required by the appropriate university office.\n\nI kindly ask that my request and the supporting information I submit be reviewed in accordance with the university's applicable procedures. I understand that this letter is a personal request and does not guarantee approval or a refund. Please let me know if further information or documents are needed to consider my request.\n\nThank you for your time and consideration.`;

function enhanceHome() {
  const app = document.querySelector("#app");
  if (!app || app.dataset.homeEnhanced === "true") return;
  const cards = [...app.querySelectorAll(".school-card")];
  if (!cards.length) return;
  const fuk = cards.find((card) => card.querySelector('[data-school="fuk"]'));
  if (fuk) {
    fuk.classList.add("fuk-featured");
    fuk.querySelector("h3")?.insertAdjacentHTML("afterbegin", '<span class="featured-label">START HERE</span>');
    fuk.parentElement?.prepend(fuk);
  }
  app.dataset.homeEnhanced = "true";
}

function enhanceLetter() {
  const app = document.querySelector("#app");
  const paper = app?.querySelector("#print-document.letter");
  if (!paper || paper.dataset.studentLetterEnhanced === "true") return;
  paper.dataset.studentLetterEnhanced = "true";
  paper.querySelector(".legal-notice")?.remove();
  const introduction = [...paper.querySelectorAll("p")].find((item) => item.textContent.includes("I respectfully request consideration"));
  if (introduction) {
    const editor = document.createElement("div");
    editor.className = "student-letter-body";
    editor.contentEditable = "true";
    editor.setAttribute("role", "textbox");
    editor.setAttribute("aria-label", "Letter body. Edit this text so the letter is written in your own words.");
    editor.setAttribute("data-placeholder", "Write your letter in your own words…");
    editor.textContent = LETTER_BODY;
    introduction.replaceWith(editor);
  }
  const title = paper.querySelector("h2");
  if (title && !title.textContent.toLowerCase().includes("student")) title.textContent = "Student's Personal Request";
  addSaveButton(app, paper);
}

function addSaveButton(app, paper) {
  if (app.querySelector("[data-save-phone]")) return;
  const actions = app.querySelector(".review-actions");
  if (!actions) return;
  const button = document.createElement("button");
  button.type = "button";
  button.className = "secondary-button";
  button.dataset.savePhone = "true";
  button.textContent = "Save to phone / device";
  button.addEventListener("click", async () => {
    const content = `<!doctype html><html><head><meta charset="utf-8"><title>Student request</title><style>body{font:12pt/1.5 'Times New Roman',serif;max-width:760px;margin:40px auto;padding:24px;color:#111}.student-letter-body{white-space:pre-wrap} @media print{body{margin:0}}</style></head><body>${paper.innerHTML}</body></html>`;
    const file = new File([content], "student-fees-request.html", { type: "text/html" });
    if (navigator.canShare?.({ files: [file] })) {
      try { await navigator.share({ files: [file], title: "Save student request" }); return; } catch (error) { if (error.name === "AbortError") return; }
    }
    const link = document.createElement("a");
    link.href = URL.createObjectURL(file);
    link.download = file.name;
    link.click();
    setTimeout(() => URL.revokeObjectURL(link.href), 1000);
  });
  actions.prepend(button);
}

function applyEnhancements() {
  enhanceHome();
  enhanceLetter();
}

const observer = new MutationObserver(applyEnhancements);
observer.observe(document.querySelector("#app") ?? document.documentElement, { childList: true, subtree: true });
applyEnhancements();
