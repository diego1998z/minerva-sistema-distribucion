import test from "node:test";
import assert from "node:assert/strict";
import {readFile} from "node:fs/promises";

const pages = [
  "employee/inventory.js",
  "employee/orders.js",
  "employee/order-detail.js",
  "employee/sales.js",
  "customer/catalog.js",
  "customer/cart.js",
  "customer/orders.js",
  "customer/order-detail.js"
];

test("commercial units are rendered throughout inventory, sales and order journeys", async () => {
  for (const page of pages) {
    const source = await readFile(
      new URL(`../../main/resources/static/js/pages/${page}`, import.meta.url), "utf8");
    assert.match(source, /unit-format\.mjs/, `${page} debe usar el formateador compartido`);
    assert.match(source, /(presentationLabel|quantityLabel)/,
      `${page} debe rotular la unidad o presentación comercial`);
  }
});
