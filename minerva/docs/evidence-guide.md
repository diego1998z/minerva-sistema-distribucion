# Guía de evidencias académicas

Esta guía define las figuras previstas para los capítulos 7 a 13. Antes de
capturar, cerrá las herramientas de desarrollo que muestren tokens y ocultá
variables, credenciales, correos, documentos de identidad y datos personales
que no sean indispensables.

Todas las figuras deben utilizar el siguiente pie:

> Fuente: Elaboración propia a partir del sistema Minerva.

## Lista de figuras

### FIGURA 1. Suite automatizada Java

- Mostrar el comando ejecutado y el resumen final.
- Deben verse el total, fallos, errores, omitidas y `BUILD SUCCESS`.
- La captura debe corresponder a la versión entregada, no a una ejecución vieja.
- No mostrar variables de entorno ni credenciales de PostgreSQL.

**Título:** Resultado satisfactorio de la suite automatizada Java.

### FIGURA 2. Pruebas automatizadas JavaScript

- Mostrar la ejecución completa mediante Node Test Runner.
- Deben verse los totales de pruebas aprobadas y fallidas.
- No recortar la línea que identifica el comando.

**Título:** Resultado satisfactorio de las pruebas automatizadas del frontend.

### FIGURA 3. Servicios desplegados en Railway

- Mostrar el servicio de Minerva y PostgreSQL dentro del proyecto.
- Ocultar las pestañas o paneles de variables, conexiones y secretos.
- No mostrar tokens, claves, host privado o cadena de conexión.

**Título:** Servicios de Minerva y PostgreSQL desplegados en Railway.

### FIGURA 4. Interfaz ADMIN

- Mostrar el menú lateral y una pantalla administrativa funcional.
- Preferir dashboard o productos e inventario con datos no sensibles.
- No mostrar credenciales de acceso ni información personal innecesaria.

**Título:** Interfaz principal del usuario con rol ADMIN.

### FIGURA 5. Interfaz ALMACENISTA

- Mostrar productos e inventario.
- Deben verse las opciones autorizadas para registrar entrada o pérdida y
  consultar movimientos.

**Título:** Interfaz de gestión de inventario para el rol ALMACENISTA.

### FIGURA 6. Interfaz VENDEDOR

- Mostrar pedidos, ventas o el detalle de un pedido.
- Debe apreciarse que el menú corresponde al rol autenticado.

**Título:** Interfaz operativa para el rol VENDEDOR.

### FIGURA 7. Interfaz CLIENTE

- Mostrar el catálogo y el carrito, o el catálogo y los pedidos propios.
- Usar datos de demostración y ocultar información personal.

**Título:** Catálogo y proceso de compra del usuario con rol CLIENTE.

### FIGURA 8. Exportación CSV y XLSX

- Mostrar los filtros visibles de movimientos de inventario.
- Incluir evidencia de los archivos descargados.
- En XLSX deben verse las hojas `Movimientos` y `Resumen`.
- Revisar que las filas no contengan datos personales o secretos.

**Título:** Exportación de movimientos de inventario en formatos CSV y XLSX.

### FIGURA 9. Liveness y readiness

- Mostrar en el navegador las respuestas de `/livez` y `/readyz`.
- Debe verse el dominio y la respuesta satisfactoria.
- No interpretar una captura puntual como disponibilidad histórica.

**Título:** Verificación operativa mediante liveness y readiness.

**Evidencia real disponible:**
`entrega/evidencias/operaciones/VALIDACION_OPERATIVA_2026-11-28.md` y
`entrega/evidencias/operaciones/operational-validation-2026-11-28.json`. Incluye
el run manual exitoso, consultas `GET` sanitizadas, una revalidación posterior
con `X-Request-ID` y la configuración productiva de Railway.

### FIGURA 10. GitHub Actions

- Mostrar el workflow, la rama `main`, el commit evaluado y el estado exitoso.
- Deben distinguirse los checks Java y JavaScript cuando ambos estén activos.
- No abrir logs que contengan datos sensibles.

**Título:** Ejecución satisfactoria del pipeline de integración continua.

**Runs reales disponibles:**

- CI: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46183045581
- CodeQL: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46183045595
- Liveness manual: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46183771231

### FIGURA 11. Logs JSON y correlación

- Mostrar una línea JSON completa y su `requestId`.
- Mostrar el mismo `X-Request-ID` en la respuesta HTTP.
- Redactar identificadores personales y no mostrar tokens ni cuerpos.

**Título:** Correlación de una solicitud mediante logs JSON estructurados.

**Evidencia real disponible:** la validación operativa del 28 de noviembre de
2026 registra los atributos Railway `@timestamp`, `logger_name`, `thread_name` y
`level_value`, además de dos identificadores de solicitud sanitizados. No se
copiaron mensajes ni datos sensibles.

### FIGURA 12. Métricas operativas y de negocio

- Mostrar `/actuator/prometheus` autenticado como ADMIN.
- Deben verse una métrica HTTP y `minerva_business_operations_total`.
- No mostrar el JWT utilizado.

**Título:** Métricas técnicas y de operaciones críticas de Minerva.

### FIGURA 13. Backup cifrado programado

- Mostrar el workflow `PostgreSQL backup` exitoso desde la rama predeterminada.
- Mostrar únicamente nombre, tamaño, hash y retención del artefacto.
- No abrir secrets, URL de base de datos ni archivo descifrado.

**Título:** Generación programada de backup cifrado de PostgreSQL.

**Evidencia real disponible:** el run manual
https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46209330798
terminó correctamente contra el proxy permanente actual y generó un dump
cifrado con hash válido. La auditoría no encontró dump plano ni marcadores de
credenciales en los logs.

### FIGURA 14. Restauración en ambiente aislado

- Mostrar el step `Restore and verify in isolated PostgreSQL` exitoso y el
  reporte sanitizado del artefacto.
- Debe verse `isolatedDatabase: true`, `productionRestoreAttempted: false` y la
  validación de estructura, sin abrir el dump ni mostrar datos de negocio.
- Aclarar que la duración observada no es un RTO productivo.

**Título:** Prueba controlada de restauración de PostgreSQL.

**Evidencia real disponible:** el run
https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46209330798
restauró el backup en un PostgreSQL 18 efímero del runner y validó su estructura.
El artefacto contiene un reporte sanitizado; no contiene dump plano.

### FIGURA 15. Ticket de incidente cerrado

- Mostrar prioridad, impacto, evidencia, recuperación y cierre.
- Asociar el ticket al commit o acción correctiva cuando exista.
- Redactar datos de usuarios y detalles internos innecesarios.

**Título:** Trazabilidad de la atención de un incidente operativo.

**Simulación académica disponible:**
https://github.com/diego1998z/minerva-sistema-distribucion/issues/1. El título y
el cuerpo aclaran que no ocurrió una caída real; contiene prioridad, detección,
diagnóstico, resolución, validación y comentario de cierre.

## Reglas de redacción y custodia

1. Preparar cuentas académicas de demostración; no publicar contraseñas.
2. Recortar únicamente elementos irrelevantes, sin ocultar el resultado que se
   pretende demostrar.
3. Aplicar difuminado opaco a tokens, correos, DNI, RUC u otros identificadores.
4. Revisar también la barra de direcciones, consola, descargas y notificaciones.
5. Guardar los originales en una ubicación privada y utilizar copias redactadas
   en el documento.
6. Registrar fecha, versión o commit asociado con cada evidencia.
7. No afirmar métricas, SLA o controles que la figura no demuestre.

## Checklist antes de insertar una figura

- [ ] La imagen demuestra la función indicada.
- [ ] El sistema corresponde a la versión evaluada.
- [ ] No aparecen contraseñas, tokens, variables o cadenas de conexión.
- [ ] No aparecen datos personales innecesarios.
- [ ] El título coincide con esta guía.
- [ ] Se incluyó el pie de fuente establecido.
- [ ] Se registró la fecha y el commit de referencia.
