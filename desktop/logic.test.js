import test from "node:test";
import assert from "node:assert/strict";
import { isValidMoney, sectionsFor, validateField } from "./logic.js";

test("accepts manual non-negative NGN amounts without transforming them", () => {
  assert.equal(isValidMoney("1,234,567.89"), true);
  assert.equal(isValidMoney("0"), true);
  assert.equal(isValidMoney("12,500.00"), true);
  assert.equal(isValidMoney("12,500.009"), false);
  assert.equal(isValidMoney("12,34"), false);
  assert.equal(isValidMoney("-1"), false);
});

test("school config drives form sections and validation", () => {
  const school = {
    fields: [
      { id: "full_name", type: "text", required: true },
      { id: "session", type: "choice", source: "academic_sessions", required: true },
      { id: "refund_amount", type: "money", required: true },
      { id: "account_number", type: "digits", required: true, length: 10 },
      { id: "eligibility_category", type: "choice", source: "eligibility_categories", required: true },
    ],
  };
  assert.deepEqual(sectionsFor(school), ["student", "fees", "bank", "extras"]);
  assert.equal(validateField({ type: "digits", required: true, length: 10 }, "0000000000"), null);
  assert.equal(validateField({ type: "phone", required: true }, "+2348012345678"), null);
  assert.ok(validateField({ type: "money", required: true }, "-1"));
  assert.equal(validateField({ type: "text", required: null }, ""), null);
});

test("a school with no eligibility fields has no eligibility step", () => {
  const school = {
    fields: [
      { id: "full_name", type: "text", required: true },
      { id: "session", type: "choice", source: "academic_sessions", required: true },
      { id: "refund_amount", type: "money", required: true },
      { id: "account_number", type: "digits", required: true, length: 10 },
    ],
  };
  assert.deepEqual(sectionsFor(school), ["student", "fees", "bank"]);
});
