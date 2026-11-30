import {request} from "../../core/api.js";
import {el, busy} from "../../core/dom.js";
import {dateTime} from "../../core/format.js";
import {partyDisplayName} from "../../core/unit-format.mjs";
import {employeeShell} from "../../ui/shells.js";
import {badge, button, card, errorState, field, heading, loadingState, table} from "../../ui/components.js";
import {toast, fieldErrors, confirmDialog} from "../../ui/feedback.js";

export function renderParties({session}) {
  const root = el("div", {className: "mx-auto grid max-w-7xl gap-6"}, [
    heading("Clientes y proveedores", "Edición segura y baja lógica sin perder historial."),
    loadingState("Cargando terceros…")
  ]);
  employeeShell(session, root);
  load();

  async function load() {
    try {
      const canCustomers = ["ADMIN", "VENDEDOR"].includes(session.role);
      const canSuppliers = ["ADMIN", "ALMACENISTA"].includes(session.role);
      const includeInactive = session.role === "ADMIN";
      const [customers, suppliers] = await Promise.all([
        canCustomers ? request("/api/v1/customers", {
          token: session.accessToken, query: {includeInactive}
        }) : Promise.resolve([]),
        canSuppliers ? request("/api/v1/suppliers", {
          token: session.accessToken, query: {includeInactive}
        }) : Promise.resolve([])
      ]);
      root.replaceChildren(
        heading("Clientes y proveedores", "Los registros inactivos conservan todo su historial y pueden reactivarse."),
        canCustomers ? customerSection(customers) : null,
        canSuppliers ? supplierSection(suppliers) : null
      );
    } catch (error) {
      root.replaceChildren(errorState(error.message, load));
    }
  }

  function customerSection(customers) {
    return el("div", {className: "grid gap-5 xl:grid-cols-[360px_1fr]"}, [
      card([el("h2", {className: "mb-4 text-xl font-bold text-primary", text: "Registrar cliente"}), customerCreateForm()]),
      card([
        el("h2", {className: "mb-4 text-xl font-bold text-primary", text: "Clientes"}),
        table([
          {label: "Cliente", render: customer => el("div", {}, [
            el("b", {text: partyDisplayName(customer, "Cliente sin nombre")}),
            customer.businessName && customer.fullName !== customer.businessName
              ? el("p", {className: "text-xs text-on-surface-variant", text: customer.fullName}) : null
          ])},
          {label: "Contacto", render: customer => el("div", {}, [
            el("span", {text: customer.phoneNumber || "Sin teléfono"}),
            customer.ruc ? el("p", {className: "text-xs text-on-surface-variant", text: `RUC ${customer.ruc}`}) : null
          ])},
          {label: "Registro", render: customer => el("span", {text: dateTime(customer.registrationDate)})},
          {label: "Estado", render: customer => badge(customer.active ? "Activo" : "Inactivo", customer.active ? "success" : "error")},
          {label: "Acciones", render: customer => actionButtons("customer", customer)}
        ], customers, {empty: "No hay clientes registrados."})
      ])
    ]);
  }

  function supplierSection(suppliers) {
    return el("div", {className: "grid gap-5 xl:grid-cols-[360px_1fr]"}, [
      card([el("h2", {className: "mb-4 text-xl font-bold text-primary", text: "Registrar proveedor"}), supplierCreateForm()]),
      card([
        el("h2", {className: "mb-4 text-xl font-bold text-primary", text: "Proveedores"}),
        table([
          {label: "Proveedor", render: supplier => el("b", {text: partyDisplayName(supplier, "Proveedor sin nombre")})},
          {label: "RUC", render: supplier => el("span", {text: supplier.ruc || "Sin RUC"})},
          {label: "Teléfono", render: supplier => el("span", {text: supplier.phoneNumber || "Sin teléfono"})},
          {label: "Estado", render: supplier => badge(supplier.active ? "Activo" : "Inactivo", supplier.active ? "success" : "error")},
          {label: "Acciones", render: supplier => actionButtons("supplier", supplier)}
        ], suppliers, {empty: "No hay proveedores registrados."})
      ])
    ]);
  }

  function actionButtons(type, party) {
    const edit = button("Editar", {tone: "ghost", onClick: () =>
      type === "customer" ? editCustomer(party) : editSupplier(party)});
    const actions = [edit];
    if (session.role === "ADMIN") {
      actions.push(button(party.active ? "Desactivar" : "Reactivar", {
        tone: party.active ? "danger" : "primary",
        onClick: () => changeStatus(type, party)
      }));
    }
    return el("div", {className: "flex flex-wrap gap-2"}, actions);
  }

  function customerCreateForm() {
    const form = el("form", {className: "grid gap-4", attrs: {novalidate: true}});
    const submit = button("Registrar cliente", {type: "submit"});
    form.append(
      field({name: "fullName", label: "Nombre completo", maxLength: 100}),
      field({name: "phoneNumber", label: "Teléfono", required: false, maxLength: 9}),
      submit
    );
    form.addEventListener("submit", event => submitCreate(event, form, submit, "/api/v1/customers", {
      fullName: value(form, "fullName"), phoneNumber: nullableValue(form, "phoneNumber")
    }, "Cliente registrado."));
    return form;
  }

  function supplierCreateForm() {
    const form = el("form", {className: "grid gap-4", attrs: {novalidate: true}});
    const submit = button("Registrar proveedor", {type: "submit"});
    form.append(
      field({name: "supplierName", label: "Nombre del proveedor", maxLength: 100}),
      field({name: "ruc", label: "RUC", required: false, maxLength: 11}),
      field({name: "phoneNumber", label: "Teléfono", required: false, maxLength: 9}),
      submit
    );
    form.addEventListener("submit", event => submitCreate(event, form, submit, "/api/v1/suppliers", {
      supplierName: value(form, "supplierName"),
      ruc: nullableValue(form, "ruc"),
      phoneNumber: nullableValue(form, "phoneNumber")
    }, "Proveedor registrado."));
    return form;
  }

  function editCustomer(customer) {
    const fields = [
      inputField("Nombre completo", "fullName", customer.fullName, {maxLength: 100}),
      inputField("Teléfono", "phoneNumber", customer.phoneNumber, {required: false, maxLength: 9}),
      inputField("Razón social", "businessName", customer.businessName, {required: false, maxLength: 150}),
      inputField("Nombre legal", "legalName", customer.legalName, {required: false, maxLength: 150}),
      inputField("RUC", "ruc", customer.ruc, {required: false, maxLength: 11}),
      inputField("Dirección", "address", customer.address, {required: false, maxLength: 255}),
      inputField("Dirección de entrega", "defaultDeliveryAddress", customer.defaultDeliveryAddress, {required: false, maxLength: 255}),
      inputField("Contacto de entrega", "defaultDeliveryContact", customer.defaultDeliveryContact, {required: false, maxLength: 150}),
      inputField("Teléfono de entrega", "defaultDeliveryPhone", customer.defaultDeliveryPhone, {required: false, maxLength: 20})
    ];
    editDialog(`Editar ${partyDisplayName(customer, "cliente")}`, fields, async form => {
      await request(`/api/v1/customers/${encodeURIComponent(customer.customerId)}`, {
        method: "PATCH", token: session.accessToken, body: {
          fullName: value(form, "fullName"),
          phoneNumber: nullableValue(form, "phoneNumber"),
          businessName: nullableValue(form, "businessName"),
          legalName: nullableValue(form, "legalName"),
          ruc: nullableValue(form, "ruc"),
          address: nullableValue(form, "address"),
          defaultDeliveryAddress: nullableValue(form, "defaultDeliveryAddress"),
          defaultDeliveryContact: nullableValue(form, "defaultDeliveryContact"),
          defaultDeliveryPhone: nullableValue(form, "defaultDeliveryPhone"),
          version: customer.version
        }
      });
    });
  }

  function editSupplier(supplier) {
    const fields = [
      inputField("Nombre del proveedor", "supplierName", supplier.supplierName, {maxLength: 100}),
      inputField("RUC", "ruc", supplier.ruc, {required: false, maxLength: 11}),
      inputField("Teléfono", "phoneNumber", supplier.phoneNumber, {required: false, maxLength: 9})
    ];
    editDialog(`Editar ${partyDisplayName(supplier, "proveedor")}`, fields, async form => {
      await request(`/api/v1/suppliers/${encodeURIComponent(supplier.supplierId)}`, {
        method: "PATCH", token: session.accessToken, body: {
          supplierName: value(form, "supplierName"),
          ruc: nullableValue(form, "ruc"),
          phoneNumber: nullableValue(form, "phoneNumber"),
          version: supplier.version
        }
      });
    });
  }

  function editDialog(title, fields, save) {
    const dialog = el("dialog", {
      className: "w-[min(44rem,calc(100%-2rem))] rounded-xl bg-white p-0 shadow-2xl",
      attrs: {"aria-labelledby": "party-dialog-title"}
    });
    const form = el("form", {className: "grid gap-4 p-6", attrs: {novalidate: true}});
    const message = el("p", {className: "hidden rounded-lg p-3", attrs: {role: "alert"}});
    const cancel = button("Cancelar", {tone: "ghost", onClick: () => dialog.close()});
    const submit = button("Guardar cambios", {type: "submit"});
    form.append(
      el("h2", {className: "text-xl font-bold text-primary", text: title, attrs: {id: "party-dialog-title"}}),
      ...fields.map(item => item.label),
      message,
      el("div", {className: "flex justify-end gap-3"}, [cancel, submit])
    );
    form.addEventListener("submit", async event => {
      event.preventDefault();
      fieldErrors(form);
      message.classList.add("hidden");
      if (!form.checkValidity()) return form.reportValidity();
      busy(submit, true);
      try {
        await save(form);
        dialog.close();
        toast("Información actualizada.");
        await load();
      } catch (error) {
        fieldErrors(form, error.fieldErrors);
        message.className = "rounded-lg bg-error-container p-3 text-error";
        message.textContent = error.status === 409
          ? "El registro cambió o entra en conflicto con otro. Recargá los datos e intentá nuevamente."
          : error.message;
      } finally {
        busy(submit, false);
      }
    });
    dialog.append(form);
    dialog.addEventListener("close", () => dialog.remove());
    document.body.append(dialog);
    dialog.showModal();
  }

  async function changeStatus(type, party) {
    const active = party.active;
    const name = partyDisplayName(party, type === "customer" ? "cliente" : "proveedor");
    const accepted = await confirmDialog({
      title: active ? `Desactivar ${name}` : `Reactivar ${name}`,
      message: active
        ? "No podrá utilizarse en operaciones nuevas, pero su historial seguirá disponible."
        : "Volverá a estar disponible en selectores y operaciones nuevas.",
      confirmLabel: active ? "Desactivar" : "Reactivar",
      danger: active
    });
    if (!accepted) return;
    const id = type === "customer" ? party.customerId : party.supplierId;
    const base = type === "customer" ? "customers" : "suppliers";
    try {
      if (active) {
        await request(`/api/v1/${base}/${encodeURIComponent(id)}`, {
          method: "DELETE", token: session.accessToken, query: {version: party.version}
        });
      } else {
        await request(`/api/v1/${base}/${encodeURIComponent(id)}/reactivate`, {
          method: "POST", token: session.accessToken, body: {version: party.version}
        });
      }
      toast(active ? "Registro desactivado." : "Registro reactivado.");
      await load();
    } catch (error) {
      toast(error.status === 409 ? "El registro cambió. Recargá e intentá nuevamente." : error.message, {tone: "error"});
    }
  }

  async function submitCreate(event, form, submit, path, body, success) {
    event.preventDefault();
    fieldErrors(form);
    if (!form.checkValidity()) return form.reportValidity();
    busy(submit, true);
    try {
      await request(path, {method: "POST", token: session.accessToken, body});
      toast(success);
      await load();
    } catch (error) {
      fieldErrors(form, error.fieldErrors);
      toast(error.message, {tone: "error"});
    } finally {
      busy(submit, false);
    }
  }
}

function inputField(labelText, name, current, options = {}) {
  const label = field({
    name, label: labelText, value: current ?? "", required: options.required ?? true,
    maxLength: options.maxLength
  });
  return {label, control: label.querySelector("[name]")};
}
function value(form, name) { return form.elements.namedItem(name).value.trim(); }
function nullableValue(form, name) { return value(form, name) || null; }
