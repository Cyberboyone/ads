import { sectionFor, sectionsFor, validateField } from "./logic.js";

const app = document.querySelector("#app");
const homeButton = document.querySelector("#home-button");
const configFiles = ["ui.json", "atbu.json", "fuk.json", "other.json"];
const sectionTitles = {
  student: "Student details",
  fees: "Fee details",
  bank: "Bank details",
  extras: "Eligibility and attachments",
};
const state = {
  schools: [],
  page: "schools",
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

const schoolRoots = ["./schools", "../app/src/main/assets/schools"];

async function loadSchools() {
  // The downloadable single-file bundle injects the templates directly, so it
  // also works when opened from disk without a web server.
  if (Array.isArray(globalThis.__NELFUND_SCHOOLS__)) {
    state.schools = globalThis.__NELFUND_SCHOOLS__;
    render();
    return;
  }
  let lastError = new Error("School templates could not be loaded.");
  for (const root of schoolRoots) {
    try {
      const results = await Promise.all(configFiles.map(async (file) => {
        const response = await fetch(`${root}/${file}`);
        if (!response.ok) throw new Error(`School template ${file} could not be loaded.`);
        return response.json();
      }));
      state.schools = results;
      render();
      return;
    } catch (error) {
      lastError = error;
    }
  }
  throw lastError;
}

function render() {
  homeButton.hidden = state.page === "schools";
  if (state.page === "schools") renderSchoolPicker();
  else if (state.page === "form") renderForm();
  else renderPreview();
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
    button.addEventListener("click", () => {
      state.school = state.schools.find((school) => school.school_id === button.dataset.school);
      state.values = {};
      state.attachments = [];
      state.sections = sectionsFor(state.school);
      state.step = 0;
      state.showErrors = false;
      state.page = "form";
      render();
    });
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
  state.page = "schools";
  state.school = null;
  state.values = {};
  state.attachments = [];
  render();
});

loadSchools().catch(() => {
  app.innerHTML = `<section class="error-card"><strong>Templates could not be loaded.</strong><p>If you downloaded the desktop bundle, open its <code>index.html</code> directly. For the repository copy, serve the repository root with a local web server and open <code>desktop/index.html</code>. No student information has been sent.</p></section>`;
});

