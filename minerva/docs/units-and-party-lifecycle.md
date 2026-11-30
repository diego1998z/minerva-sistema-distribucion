# Unidades comerciales y ciclo de vida de terceros

## Modelo operativo

`unitOfMeasure` indica cómo se interpreta la cantidad de un SKU y `presentationLabel` agrega una descripción legible. Los valores admitidos son `UNIDAD`, `KG`, `G`, `L`, `ML`, `BOTELLA`, `CAJA`, `PAQUETE` y `SACO`.

- Un SKU conserva su propio stock y precio; no existe conversión automática entre presentaciones.
- `saleType=UNIDAD` admite cantidades enteras; `saleType=GRANEL` admite hasta tres decimales.
- Pedido y venta copian unidad/presentación a su detalle. Cambiar el catálogo no reescribe el historial.
- Las respuestas de producto, pedido y venta mantienen sus campos previos y agregan `unitOfMeasure` y `presentationLabel`.
- Los pedidos administrativos agregan `customerName`, pero conservan `customerId` como identidad técnica.

Ejemplo de alta de producto:

```json
{
  "saleType": "UNIDAD",
  "unitOfMeasure": "CAJA",
  "presentationLabel": "12 botellas de 625 ml"
}
```

La caja y la botella deben tener SKUs distintos si ambas se comercializan.

## Clientes y proveedores

No se realiza borrado físico. La desactivación preserva pedidos, ventas, compras y auditoría; un tercero inactivo deja de aparecer en selectores y no puede participar en operaciones nuevas, pero sigue disponible en consultas históricas.

| Operación | Clientes | Proveedores | Autorización |
|---|---|---|---|
| Editar | `PATCH /api/v1/customers/{id}` | `PATCH /api/v1/suppliers/{id}` | ADMIN y rol operativo de su dominio |
| Desactivar | `DELETE /api/v1/customers/{id}?version=n` | `DELETE /api/v1/suppliers/{id}?version=n` | Solo ADMIN |
| Reactivar | `POST /api/v1/customers/{id}/reactivate` | `POST /api/v1/suppliers/{id}/reactivate` | Solo ADMIN |
| Listar inactivos | `GET /api/v1/customers?includeInactive=true` | `GET /api/v1/suppliers?includeInactive=true` | Solo ADMIN |

PATCH y cambio de estado requieren la `version` obtenida en la última lectura. Una versión obsoleta responde `409 Conflict`; validación inválida responde `400`; rol insuficiente responde `403`. Después de un `409`, la interfaz debe recargar el registro antes de reintentar.

Los endpoints de búsqueda por ID no ocultan inactivos porque se usan para historial. Los listados normales retornan solo activos. Las restricciones de nombre, RUC y teléfono continúan aplicándose aunque el registro esté inactivo para evitar identidades duplicadas.

## Despliegue y reversión

V14 es aditiva: agrega unidad/presentación, snapshots, estado, versión, índices y permisos sin modificar V1–V13. Para una reversión de aplicación, se despliega la versión anterior y se dejan las columnas sin uso; no se eliminan columnas ni snapshots históricos. Si una baja lógica fue incorrecta, ADMIN puede reactivar el tercero.
