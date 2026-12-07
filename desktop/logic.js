export const BANK_FIELD_IDS = new Set(["account_name", "bank_name", "account_number"]);

const MONEY_PATTERN = /^(?:\d+|\d{1,3}(?:,\d{3})+)(?:\.\d{1,2})?$/;

export function sectionFor(field) {
  if (field.source === "eligibility_categories") return "extras";
  if (BANK_FIELD_IDS.has(field.id)) return "bank";
  if (field.type === "money") return "fees";
  return "student";
}

export function sectionsFor(school) {
  const sections = ["student"];
  for (const key of ["fees", "bank"]) {
    if (school.fields.some((field) => sectionFor(field) === key)) sections.push(key);
  }
  if (school.fields.some((field) => sectionFor(field) === "extras") || school.attachments) {
    sections.push("extras");
  }
  return sections;
}

export function isValidMoney(raw) {
  return MONEY_PATTERN.test(String(raw).trim());
}

export function validateField(field, raw) {
  const value = String(raw ?? "").trim();
  if (field.required === true && value.length === 0) return "This field is required.";
  if (!value) return null;

  if (field.type === "money") {
    return isValidMoney(value) ? null : "Enter a non-negative amount, such as 12500 or 12,500.00.";
  }
  if (field.type === "digits") {
    if (!/^\d+$/.test(value) || (field.length && value.length !== field.length)) {
      return field.length ? `Enter exactly ${field.length} digits.` : "Enter digits only.";
    }
  }
  if (field.type === "phone") {
    const normalized = value.replace(/[\s()-]/g, "").replace(/^\+/, "");
    if (!/^(?:0[789][01]\d{8}|234[789][01]\d{8})$/.test(normalized)) {
      return "Enter a valid Nigerian phone number.";
    }
  }
  return null;
}
