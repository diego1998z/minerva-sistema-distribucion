import test from "node:test";
import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";

const source = await readFile(
  new URL("../../main/resources/static/js/pages/employee/sales.js", import.meta.url), "utf8");

test("separates active customer selection from historical sale identity", () => {
  assert.match(source, /request\("\/api\/v1\/customers"/,
    "new-sale selector must continue loading active customers only");
  assert.doesNotMatch(source, /includeInactive/,
    "inactive customers must not return to the new-sale selector");
  assert.match(source, /sale\.customerName \|\| "Cliente no disponible"/,
    "history must render the identity embedded in each sale response");
  assert.doesNotMatch(source, /customersById/,
    "historical identity must not depend on the active selector map");
});
