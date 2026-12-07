import { sectionFor, sectionsFor, validateField } from "./logic.js";

const app = document.querySelector("#app");
const homeButton = document.querySelector("#home-button");
const themeToggle = document.querySelector("#theme-toggle");
const configFiles = ["ui.json", "atbu.json", "fuk.json", "other.json"];
const sectionTitles = {
  student: "Student details",
  fees: "Fee details",
  bank: "Bank details",
  extras: "Eligibility and attachments",
};
const state = {
  schools: [],
  page: "dashboard",
  school: null,
  values: {},
  attachments: [],
  sections: [],
  step: 0,
  showErrors: false,
};

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({
    "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;",
  })[char]);
}

function schoolName() {
  const fieldId = state.school?.pdf?.school_name_field;
  return (fieldId && state.values[fieldId]?.trim()) || state.school?.name || "the selected university";
}

function academicSessions() {
  const currentYear = new Date().getFullYear();
  return Array.from({ length: 12 }, (_, index) => {
    const start = currentYear + 1 - index;
    return `${start}/${start + 1}`;
  });
}

function templateText(value) {
  return String(value ?? "").replaceAll("{{school_name}}", schoolName());
}

async function loadSchools() {
  const results = await Promise.all(configFiles.map(async (file) => {
    const response = await fetch(`../app/src/main/assets/schools/${file}`);
    if (!response.ok) throw new Error("School templates could not be loaded.");
    return response.json();
  }));
  state.schools = results;
  render();
}

function render() {
  homeButton.hidden = state.page === "dashboard" || state.page === "schools" || state.page === "requests";
  const pageLabels = { dashboard: "Overview", schools: "New application", form: "New application", preview: "Request preview", requests: "My drafts" };
  document.querySelector("#page-label").textContent = pageLabels[state.page] ?? "Workspace";
  document.querySelectorAll("[data-nav]").forEach((item) => {
    item.classList.toggle("active", item.dataset.nav === state.page || (item.dataset.nav === "schools" && ["form", "preview"].includes(state.page)));
  });
  if (state.page === "dashboard") renderDashboard();
  else if (state.page === "schools") renderSchoolPicker();
  else if (state.page === "requests") renderRequests();
  else if (state.page === "form") renderForm();
  else renderPreview();
}

function renderDashboard() {
  app.innerHTML = `
    <section class="welcome-row">
      <div><span class="eyebrow">STUDENT WORKSPACE</span><h1>Welcome to your refund workspace</h1><p>Prepare a clear request draft for Federal University Kashere. Review every detail before you print or share it.</p></div>
      <span class="date-chip"><span class="live-dot"></span> Local draft mode</span>
    </section>
    <section class="dashboard-hero">
      <div class="hero-art" aria-hidden="true"><span class="art-ring ring-one"></span><span class="art-ring ring-two"></span><span class="art-spark">✦</span></div>
      <div class="hero-content"><span class="hero-kicker">FUK · NELFUND REFUND</span><h2>Make your next step<br/>a little simpler.</h2><p>Build a well-structured refund request, keep it on your device, and export a PDF when it’s ready.</p>
        <button class="hero-button" type="button" data-action="new">Start a new request <span>→</span></button>
      </div>
      <div class="hero-foot"><span class="hero-shield">✓</span><span><strong>Your details stay on this device</strong><small>Nothing is sent to FUK or NELFUND from this companion.</small></span></div>
    </section>
    <section class="metric-grid" aria-label="Workspace features">
      <article class="metric-card"><span class="metric-icon blue">▣</span><span class="metric-label">Templates</span><strong>${state.schools.length}</strong><small>Institution request guides</small></article>
      <article class="metric-card"><span class="metric-icon green">✓</span><span class="metric-label">Privacy</span><strong>On-device</strong><small>No account or server connection</small></article>
      <article class="metric-card"><span class="metric-icon violet">PDF</span><span class="metric-label">Export</span><strong>Print-ready</strong><small>Save or share a PDF draft</small></article>
      <article class="metric-card"><span class="metric-icon amber">↗</span><span class="metric-label">Your next step</span><strong>Review</strong><small>Confirm instructions with FUK</small></article>
    </section>
    <div class="content-heading"><div><span class="eyebrow">QUICK START</span><h2>Start with your university</h2><p>FUK template details are partial and should be confirmed with the Bursary.</p></div><button class="subtle-link" type="button" data-action="all-schools">View all templates <span>→</span></button></div>
    <section class="quick-grid">
      <article class="quick-card featured-school"><div class="school-monogram">FUK</div><div class="quick-copy"><span class="status-tag verify">VERIFY DETAILS</span><h3>Federal University Kashere</h3><p>Prepare a local request draft using the current FUK template.</p></div><button class="icon-button" aria-label="Start FUK request" type="button" data-school="fuk">→</button></article>
      <article class="quick-card draft-empty"><span class="empty-icon">▤</span><div><h3>Your drafts appear here</h3><p>This companion prepares drafts locally; it does not track university application status.</p><button class="subtle-link" type="button" data-action="requests">About local drafts <span>→</span></button></div></article>
    </section>
    <section class="privacy-strip"><span class="privacy-check">✓</span><div><strong>Unofficial tool. You stay in control.</strong><p>Requirements can change. Confirm the process with the FUK Bursary and submit through its official channel.</p></div><span class="privacy-lock">⌑</span></section>`;
  app.querySelector("[data-action='new']")?.addEventListener("click", () => { state.page = "schools"; render(); });
  app.querySelector("[data-action='all-schools']")?.addEventListener("click", () => { state.page = "schools"; render(); });
  app.querySelector("[data-action='requests']")?.addEventListener("click", () => { state.page = "requests"; render(); });
  app.querySelector("[data-school]")?.addEventListener("click", () => startSchool("fuk"));
}

function renderRequests() {
  app.innerHTML = `<section class="empty-page"><div class="empty-illustration">▤</div><span class="eyebrow">LOCAL DRAFTS</span><h1>No saved applications here</h1><p>This companion creates a request draft in the current browser session only. It does not store a student account, submit applications, or track approvals.</p><button class="primary-button" type="button" data-action="new">Prepare a request</button><a class="back-link" href="#" data-action="overview">← Back to overview</a></section>`;
  app.querySelector("[data-action='new']")?.addEventListener("click", () => { state.page = "schools"; render(); });
  app.querySelector("[data-action='overview']")?.addEventListener("click", (event) => { event.preventDefault(); state.page = "dashboard"; render(); });
}

function startSchool(schoolId) {
  state.school = state.schools.find((school) => school.school_id === schoolId);
  if (!state.school) return;
  state.values = {};
  state.attachments = [];
  state.sections = sectionsFor(state.school);
  state.step = 0;
  state.showErrors = false;
  state.page = "form";
  render();
}

function renderSchoolPicker() {
  app.innerHTML = `
    <section class="hero">
      <div>
        <span class="eyebrow">Offline desktop companion</span>
        <h1>Prepare a request.<br />Keep it on your terms.</h1>
        <p class="hero-copy">A simple desktop form for preparing a school-fee refund request. Review the draft, then use your browser's print dialog to save a PDF and submit it yourself through your school's channel.</p>
      </div>
      <aside class="privacy-card">
        <strong>PRIVATE BY DESIGN</strong>
        <p>Request details stay in this browser tab. This page sends no student information to a server and does not contact NELFUND or a university.</p>
      </aside>
    </section>
    <div class="section-heading">
      <div><h2>Choose a university</h2><p>Templates include source notes and unresolved details.</p></div>
      <span class="eyebrow">${state.schools.length} templates</span>
    </div>
    <section class="school-grid" aria-label="University templates">
      ${state.schools.map((school) => `
        <article class="school-card ${school.school_id === "other" ? "general" : ""}">
          <h3>${escapeHtml(school.name)}</h3>
          <div class="status">${school.status === "partial" ? "PARTIAL · VERIFY BEFORE USE" : "GENERAL TEMPLATE · NOT VERIFIED"}</div>
          <p class="note">${escapeHtml(school.status_note)}</p>
          <button class="primary-button" type="button" data-school="${escapeHtml(school.school_id)}">Start a local draft <span aria-hidden="true">→</span></button>
        </article>`).join("")}
    </section>
    <p class="disclaimer">Unofficial helper only. No request is submitted, approved, or described as official by this page. Drafts are held in memory for this tab only and disappear when you reload or close it.</p>`;

  app.querySelectorAll("[data-school]").forEach((button) => {
    button.addEventListener("click", () => startSchool(button.dataset.school));
  });
}

function fieldError(field) {
  return state.showErrors ? validateField(field, state.values[field.id] ?? "") : null;
}

function fieldControl(field) {
  const value = state.values[field.id] ?? "";
  const error = fieldError(field);
  const required = field.required === true;
  const hint = field.required === null ? "Requirement not confirmed by the school." : "";
  const inputId = `field-${field.id}`;
  let control;
  if (field.type === "choice") {
    const options = field.source === "academic_sessions" ? academicSessions() : state.school.eligibility_categories ?? [];
    control = `<select id="${escapeHtml(inputId)}" data-field="${escapeHtml(field.id)}" class="${error ? "invalid" : ""}" ${required ? "required" : ""}>
      <option value="">Choose an option</option>
      ${options.map((option) => `<option value="${escapeHtml(option)}" ${value === option ? "selected" : ""}>${escapeHtml(option)}</option>`).join("")}
    </select>`;
  } else {
    const inputMode = field.type === "money" ? "decimal" : field.type === "digits" ? "numeric" : field.type === "phone" ? "tel" : "text";
    control = `<input id="${escapeHtml(inputId)}" data-field="${escapeHtml(field.id)}" type="text" inputmode="${inputMode}" value="${escapeHtml(value)}" class="${error ? "invalid" : ""}" autocomplete="off" ${required ? "aria-required=\"true\"" : ""} ${field.type === "digits" && field.length ? `maxlength="${field.length}"` : ""} />`;
  }
  return `<div class="field">
    <label for="${escapeHtml(inputId)}">${escapeHtml(field.label)}${required ? " *" : ""}</label>
    ${control}
    <p class="${error ? "error" : "hint"}" data-feedback-for="${escapeHtml(field.id)}" ${error || hint ? "" : "hidden"}>${escapeHtml(error || hint)}</p>
  </div>`;
}

function renderForm() {
  const school = state.school;
  const section = state.sections[state.step];
  const fields = school.fields.filter((field) => sectionFor(field) === section);
  const currentError = state.showErrors && fields.some((field) => fieldError(field));
  app.innerHTML = `
    <div class="wizard-header">
      <div><span class="eyebrow">Step ${state.step + 1} of ${state.sections.length}</span><h1>${escapeHtml(sectionTitles[section])}</h1><div class="wizard-school">${escapeHtml(school.name)}</div></div>
      <span class="offline-pill"><i></i> DRAFT IN THIS TAB</span>
    </div>
    <div class="wizard-layout">
      <nav class="step-nav" aria-label="Request steps">
        ${state.sections.map((key, index) => `<div class="step-link ${index === state.step ? "active" : ""}"><span class="step-number">${index + 1}</span><span>${escapeHtml(sectionTitles[key])}</span></div>`).join("")}
      </nav>
      <section class="form-card">
        <h2>${escapeHtml(sectionTitles[section])}</h2>
        <p class="form-intro">Add the details you have. Items with an unconfirmed requirement are not silently made mandatory.</p>
        ${state.step === 0 ? `<div class="config-warning">${escapeHtml(school.status_note)}</div>` : ""}
        <div class="field-grid">${fields.map(fieldControl).join("")}</div>
        ${section === "extras" && school.attachments ? `
          <div class="attachment-box">
            <h3>Attachments</h3>
            <p>${escapeHtml(school.attachments.note)} Any file type may be selected. File contents stay in this tab and are not embedded in the PDF; attach them separately when you submit.</p>
            <div class="attachment-entry"><input id="attachment-files" type="file" multiple /></div>
            ${state.attachments.length ? `<ul class="attachment-list">${state.attachments.map((file, index) => `<li><span>${escapeHtml(file.name)}</span><button type="button" data-remove-attachment="${index}">Remove</button></li>`).join("")}</ul>` : ""}
          </div>` : ""}
        <p class="error" role="alert" data-form-error ${currentError ? "" : "hidden"}>Please correct the highlighted fields before continuing.</p>
        <div class="form-actions">
          <button class="secondary-button" type="button" data-action="back">${state.step === 0 ? "Cancel" : "Back"}</button>
          <div class="actions-right"><button class="primary-button" type="button" data-action="next">${state.step === state.sections.length - 1 ? "Review request" : "Continue"} →</button></div>
        </div>
      </section>
    </div>`;
  bindFormEvents(fields);
}

function refreshFieldFeedback(input, field, fields) {
  if (!field) return;
  const error = validateField(field, input.value);
  input.classList.toggle("invalid", Boolean(error));
  const feedback = input.closest(".field")?.querySelector("[data-feedback-for]");
  if (feedback) {
    feedback.textContent = error ?? (field.required === null ? "Requirement not confirmed by the school." : "");
    feedback.className = error ? "error" : "hint";
    feedback.hidden = !error && field.required !== null;
  }
  const formError = app.querySelector("[data-form-error]");
  if (formError) {
    formError.hidden = !fields.some((item) => validateField(item, state.values[item.id] ?? ""));
  }
}

function bindFormEvents(fields) {
  app.querySelectorAll("[data-field]").forEach((input) => {
    const update = () => {
      state.values[input.dataset.field] = input.value;
      if (state.showErrors) refreshFieldFeedback(input, fields.find((field) => field.id === input.dataset.field), fields);
    };
    input.addEventListener("input", update);
    input.addEventListener("change", update);
  });
  const attachmentInput = app.querySelector("#attachment-files");
  attachmentInput?.addEventListener("change", () => {
    for (const file of attachmentInput.files ?? []) {
      const duplicate = state.attachments.some((existing) =>
        existing.name === file.name && existing.size === file.size && existing.lastModified === file.lastModified,
      );
      if (!duplicate) state.attachments.push(file);
    }
    renderForm();
  });
  app.querySelectorAll("[data-remove-attachment]").forEach((button) => {
    button.addEventListener("click", () => {
      state.attachments.splice(Number(button.dataset.removeAttachment), 1);
      renderForm();
    });
  });
  app.querySelector("[data-action='back']")?.addEventListener("click", () => {
    if (state.step === 0) {
      state.page = "schools";
      state.school = null;
    } else state.step -= 1;
    state.showErrors = false;
    render();
  });
  app.querySelector("[data-action='next']")?.addEventListener("click", () => {
    const invalid = fields.some((field) => validateField(field, state.values[field.id] ?? ""));
    if (invalid) {
      state.showErrors = true;
      renderForm();
      return;
    }
    state.showErrors = false;
    if (state.step === state.sections.length - 1) state.page = "preview";
    else state.step += 1;
    render();
  });
}

function printContent() {
  const school = state.school;
  const notice = templateText(school.pdf.unofficial_notice);
  const title = templateText(school.pdf.title);
  const details = school.fields.map((field) => ({ field, value: state.values[field.id] ?? "" })).filter(({ value }) => value.trim());
  const selectedNameField = school.pdf.school_name_field;
  let body;
  if (school.format === "letter") {
    const senderIds = new Set(["full_name", "matric_number", "registration_number", "department", "faculty", "phone_number"]);
    const bankIds = new Set(["account_name", "bank_name", "account_number"]);
    const sender = details.filter(({ field }) => senderIds.has(field.id));
    const requestDetails = details.filter(({ field }) => !senderIds.has(field.id) && !bankIds.has(field.id) && field.id !== selectedNameField);
    const bank = details.filter(({ field }) => bankIds.has(field.id));
    body = `
      ${selectedNameField && state.values[selectedNameField] ? `<p><strong>University:</strong> ${escapeHtml(schoolName())}</p>` : ""}
      <div class="letter-block">${sender.map(({ field, value }) => `<p><strong>${escapeHtml(field.label)}:</strong> ${escapeHtml(value)}</p>`).join("")}</div>
      <p><strong>Date:</strong> ${escapeHtml(new Date().toLocaleDateString())}</p>
      <div class="letter-block"><p>${escapeHtml(templateText(school.addressee))}</p>${(school.through ?? []).map((line) => `<p>Through: ${escapeHtml(templateText(line))}</p>`).join("")}</div>
      ${school.subject_line ? `<h3>RE: ${escapeHtml(templateText(school.subject_line))}</h3>` : ""}
      <p>I respectfully request consideration of a refund relating to NELFUND-covered institutional fees. The information below is provided for review.</p>
      ${requestDetails.length ? `<h3>Request details</h3>${requestDetails.map(({ field, value }) => `<p><strong>${escapeHtml(field.label)}:</strong> ${escapeHtml(value)}</p>`).join("")}` : ""}
      ${bank.length ? `<h3>Bank details</h3>${bank.map(({ field, value }) => `<p><strong>${escapeHtml(field.label)}:</strong> ${escapeHtml(value)}</p>`).join("")}` : ""}
      <h3>Attachments (filenames only)</h3><p>Attach selected documents separately when submitting.</p>${state.attachments.length ? `<ul>${state.attachments.map((file) => `<li>${escapeHtml(file.name)}</li>`).join("")}</ul>` : "<p>None listed</p>"}
      <p class="signature-line">Signature: ______________________________</p><p>Name: ${escapeHtml(state.values.full_name ?? "")}</p>`;
  } else {
    body = `<p>To: ${escapeHtml(templateText(school.addressee))}</p>${(school.through ?? []).map((line) => `<p>Through: ${escapeHtml(templateText(line))}</p>`).join("")}
      <table><tbody>${details.map(({ field, value }) => `<tr><td>${escapeHtml(field.label)}</td><td>${escapeHtml(value)}</td></tr>`).join("")}</tbody></table>
      ${school.attachments ? `<h3>Attachments (filenames only)</h3><p>Attach selected documents separately when submitting.</p>${state.attachments.length ? `<ul>${state.attachments.map((file) => `<li>${escapeHtml(file.name)}</li>`).join("")}</ul>` : "<p>None listed</p>"}` : ""}
      ${school.subject_line ? `<p><strong>Subject:</strong> ${escapeHtml(templateText(school.subject_line))}</p>` : ""}`;
  }
  return `<article class="paper-preview ${school.format === "letter" ? "letter" : "table"}" id="print-document">
    <div class="legal-notice">${escapeHtml(notice)}</div>
    <h2>${escapeHtml(title)}</h2>
    ${body}
  </article>`;
}

function renderPreview() {
  const school = state.school;
  app.innerHTML = `
    <div class="review-heading no-print"><span class="eyebrow">Review before printing</span><h1>Your request draft</h1><p>${escapeHtml(school.pdf.schoolNameField ? schoolName() : school.name)} · All details remain in this browser tab.</p></div>
    <div class="review-grid">
      ${printContent()}
      <aside class="review-aside no-print">
        <section class="amount-policy-card"><h3>Amounts are entered by you</h3><p>This version performs no calculations or adjustments. Check each amount and your school's requirements before printing.</p></section>
        <section class="desktop-note"><h3>Local desktop draft</h3><p>This version does not save your request after the browser tab closes. The generated PDF lists the selected attachment names; attach the files separately through your school's channel.</p></section>
      </aside>
    </div>
    <div class="review-actions no-print"><button class="secondary-button" type="button" data-action="edit">Edit request</button><button class="primary-button" type="button" id="print-button">Print / Save PDF</button></div>`;
  app.querySelector("[data-action='edit']")?.addEventListener("click", () => {
    state.page = "form";
    state.step = state.sections.length - 1;
    render();
  });
  app.querySelector("#print-button")?.addEventListener("click", () => window.print());
}

homeButton.addEventListener("click", () => {
  state.page = "dashboard";
  state.school = null;
  state.values = {};
  state.attachments = [];
  render();
});

function applyTheme(isDark) {
  document.body.classList.toggle("dark-theme", isDark);
  themeToggle.textContent = isDark ? "Light mode" : "Dark mode";
  themeToggle.setAttribute("aria-pressed", String(isDark));
  try { localStorage.setItem("fuk-refund-theme", isDark ? "dark" : "light"); } catch { /* Theme remains usable when storage is disabled. */ }
}

try { applyTheme(localStorage.getItem("fuk-refund-theme") === "dark"); } catch { applyTheme(false); }
themeToggle.addEventListener("click", () => applyTheme(!document.body.classList.contains("dark-theme")));

document.querySelectorAll("[data-nav]").forEach((item) => {
  item.addEventListener("click", (event) => {
    event.preventDefault();
    state.page = item.dataset.nav;
    if (["dashboard", "schools", "requests"].includes(state.page)) {
      state.school = null;
      state.values = {};
      state.attachments = [];
    }
    render();
  });
});

loadSchools().catch(() => {
  app.innerHTML = `<section class="error-card"><strong>Templates could not be loaded.</strong><p>Serve this repository from a local web server and open <code>desktop/index.html</code>. No student information has been sent.</p></section>`;
});
