import test from "node:test";
import assert from "node:assert/strict";
import {partyDisplayName, presentationLabel, quantityLabel} from "../../main/resources/static/js/core/unit-format.mjs";

test("formats controlled unit and optional presentation", () => {
  assert.equal(presentationLabel({unitOfMeasure: "CAJA", presentationLabel: "12 botellas de 625 ml"}),
    "caja · 12 botellas de 625 ml");
  assert.equal(quantityLabel("2.000", {unitOfMeasure: "KG"}), "2.000 kg");
});

test("prefers business identity and uses a neutral fallback", () => {
  assert.equal(partyDisplayName({businessName: "Distribuciones Minerva", fullName: "Ana Pérez"}),
    "Distribuciones Minerva");
  assert.equal(partyDisplayName({}, "Cliente no disponible"), "Cliente no disponible");
});
