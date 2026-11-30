const UNIT_LABELS = Object.freeze({
  UNIDAD: "unidad",
  KG: "kg",
  G: "g",
  L: "L",
  ML: "ml",
  BOTELLA: "botella",
  CAJA: "caja",
  PAQUETE: "paquete",
  SACO: "saco"
});

export function unitLabel(unitOfMeasure) {
  const value = String(unitOfMeasure ?? "").trim().toUpperCase();
  return UNIT_LABELS[value] ?? (value || "unidad").toLowerCase();
}

export function presentationLabel(item = {}) {
  const unit = unitLabel(item.unitOfMeasure);
  const presentation = String(item.presentationLabel ?? "").trim();
  return presentation ? `${unit} · ${presentation}` : unit;
}

export function quantityLabel(quantity, item = {}) {
  const value = quantity == null || quantity === "" ? "—" : String(quantity);
  return `${value} ${presentationLabel(item)}`;
}

export function partyDisplayName(party = {}, fallback = "Tercero no disponible") {
  return party.businessName || party.legalName || party.fullName || party.supplierName || fallback;
}
