import { sectionFor, sectionsFor, validateField } from "./logic.js";

const app = document.querySelector("#app");
const homeButton = document.querySelector("#home-button");
const configFiles = ["ui.json", "atbu.json", "fuk.json", "other.json"];
const sectionTitles = {
  student: "Student details",
  fees: "Fee details",
  bank: "Bank details",
  extras: "Eligibility",
};
const state = {
  schools: [],
  page: "schools",
  school: null,
  values: {},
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
  const title = templateText(school.pdf.title);
  const val = (id) => (state.values[id] ?? "").trim();
  const fill = (text) => {
    const missing = [...text.matchAll(/\{\{(\w+)\}\}/g)].some((match) => !val(match[1]));
    return missing ? "" : text.replace(/\{\{(\w+)\}\}/g, (_, id) => val(id));
  };
  const details = school.fields.map((field) => ({ field, value: state.values[field.id] ?? "" })).filter(({ value }) => value.trim());
  const schoolNameValue = school.pdf.school_name_field ? val(school.pdf.school_name_field) : "";
  let body;
  if (school.format === "letter") {
    const hasMatric = school.fields.some((field) => field.id === "matric_number");
    const identifierId = hasMatric ? "matric_number" : "registration_number";
    const identifierLabel = hasMatric ? "Matriculation number" : "Registration number";
    const name = val("full_name");
    const identifier = val(identifierId);
    const department = val("department");
    const faculty = val("faculty");
    const session = val("session");
    const phone = val("phone_number");
    const amount = val("refund_amount") || "________";
    const sessionText = session ? `the ${session} academic session` : "the relevant academic session";
    const who = `I, ${name || "the undersigned"}${identifier ? `, with ${identifierLabel.toLowerCase()} ${identifier}` : ""}${department ? `, a student of the Department of ${department}` : ""}${faculty ? `, Faculty of ${faculty}` : ""}`;
    const senderLines = [name, identifier ? `${identifierLabel}: ${identifier}` : "", department ? `Department of ${department}` : "", faculty ? `Faculty of ${faculty}` : "", phone ? `Phone: ${phone}` : ""].filter(Boolean);
    const bankLines = ["account_name", "bank_name", "account_number"]
      .map((id) => ({ id, field: school.fields.find((item) => item.id === id) }))
      .filter(({ id, field }) => field && val(id))
      .map(({ id, field }) => `${field.label}: ${val(id)}`);
    body = `
      ${schoolNameValue ? `<p class="strong">${escapeHtml(schoolNameValue)}</p>` : ""}
      ${senderLines.map((line, index) => `<p class="${index === 0 ? "strong" : ""}">${escapeHtml(line)}</p>`).join("")}
      <p class="gap">Date: ${escapeHtml(new Date().toLocaleDateString())}</p>
      ${school.addressee ? `<p class="gap">${escapeHtml(templateText(school.addressee))}</p>` : ""}
      ${(school.through ?? []).map((line) => fill(line)).filter(Boolean).map((line) => `<p>${escapeHtml(line)}</p>`).join("")}
      ${school.subject_line ? `<p class="strong gap">${escapeHtml(templateText(school.subject_line))}</p>` : ""}
      <p class="gap">Sir/Madam,</p>
      <p class="gap">${escapeHtml(who)}, respectfully write to request a review of the school fees I paid for ${escapeHtml(sessionText)} before the NELFUND loan was disbursed to the bursary.</p>
      <p>I paid the sum of NGN ${escapeHtml(amount)} as school fees for this session. Because the payment was made before the loan funds reached the bursary, I respectfully ask that the amount be reviewed and refunded to me.</p>
      <p>Kindly credit the refund to the bank account below, which is in my name. I confirm that the information in this letter is correct and true. I will provide my fee receipt, NELFUND loan notification, and any other document the bursary requires for verification.</p>
      ${bankLines.map((line, index) => `<p class="${index === 0 ? "gap" : ""}">${escapeHtml(line)}</p>`).join("")}
      <p>Thank you for your time and consideration. I look forward to your positive response.</p>
      <p class="gap">Yours sincerely,</p>
      <p class="signature-line">______________________________</p>
      ${name ? `<p>${escapeHtml(name)}</p>` : ""}`;
  } else {
    body = `<p>To: ${escapeHtml(templateText(school.addressee))}</p>${(school.through ?? []).map((line) => fill(line)).filter(Boolean).map((line) => `<p>Through: ${escapeHtml(line)}</p>`).join("")}
      <table><tbody>${details.map(({ field, value }) => `<tr><td>${escapeHtml(field.label)}</td><td>${escapeHtml(value)}</td></tr>`).join("")}</tbody></table>
      ${school.subject_line ? `<p><strong>Subject:</strong> ${escapeHtml(templateText(school.subject_line))}</p>` : ""}`;
  }
  return `<article class="paper-preview ${school.format === "letter" ? "letter" : "table"}" id="print-document">
    <h2>${escapeHtml(title)}</h2>
    ${body}
  </article>`;
}

function renderPreview() {
  const school = state.school;
  app.innerHTML = `
    <div class="review-heading no-print"><span class="eyebrow">Review before printing</span><h1>Your request draft</h1><p>${escapeHtml(school.pdf.school_name_field ? schoolName() : school.name)} · All details remain in this browser tab.</p></div>
    <div class="review-grid">
      ${printContent()}
      <aside class="review-aside no-print">
        <section class="amount-policy-card"><h3>Amounts are entered by you</h3><p>This version performs no calculations or adjustments. Check each amount and your school's requirements before printing.</p></section>
        <section class="desktop-note"><h3>Local desktop draft</h3><p>This version does not save your request after the browser tab closes. Print or save the PDF, then submit it through your school's channel.</p></section>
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
  render();
});

loadSchools().catch(() => {
  app.innerHTML = `<section class="error-card"><strong>Templates could not be loaded.</strong><p>If you downloaded the desktop bundle, open its <code>index.html</code> directly. For the repository copy, serve the repository root with a local web server and open <code>desktop/index.html</code>. No student information has been sent.</p></section>`;
});

