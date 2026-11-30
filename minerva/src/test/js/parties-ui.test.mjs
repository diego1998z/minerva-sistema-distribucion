import test from "node:test";
import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";

const source = await readFile(
  new URL("../../main/resources/static/js/pages/employee/parties.js", import.meta.url), "utf8");

test("offers edit and reversible lifecycle actions without physical-delete wording", () => {
  for (const text of ["Editar", "Desactivar", "Reactivar", "historial seguirá disponible"]) {
    assert.match(source, new RegExp(text));
  }
  assert.match(source, /method: "DELETE"/);
  assert.match(source, /\/reactivate/);
  assert.match(source, /version: party\.version/);
  assert.match(source, /method: "PATCH"/);
  assert.match(source, /businessName: nullableValue/);
  assert.match(source, /supplierName: value/);
  assert.match(source, /\/api\/v1\/customers\//);
  assert.match(source, /\/api\/v1\/suppliers\//);
});

test("loads inactive parties only for admin and handles conflicts accessibly", () => {
  assert.match(source, /includeInactive = session\.role === "ADMIN"/);
  assert.match(source, /aria-labelledby/);
  assert.match(source, /error\.status === 409/);
  assert.match(source, /confirmDialog/);
  assert.match(source, /operaciones nuevas/);
  assert.match(source, /historial seguirá disponible/);
});
