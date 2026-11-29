# Informe consolidado de pruebas y seguridad de Minerva

## 1. Propósito y alcance

Este informe consolida la evidencia técnica utilizada para evaluar la versión de Minerva publicada en la rama `main`. Comprende pruebas Java y JavaScript, pruebas de integración con PostgreSQL, análisis estático de seguridad, controles operativos, smoke test público, backup cifrado y restauración aislada. Los resultados corresponden al código y a las ejecuciones identificadas; no se extrapolan a cambios posteriores sin una nueva ejecución.

## 2. Versión y ambiente evaluado

| Elemento | Valor verificado |
|---|---|
| Repositorio | `diego1998z/minerva-sistema-distribucion` |
| Rama | `main` |
| Commit de la ejecución consolidada | `e7f7ba289ca1e868595da8184f4398e3b6c1d2dd` |
| Fecha de ejecución | 29 de noviembre de 2026, hora de Lima |
| Java | Eclipse Temurin 25 |
| Backend | Spring Boot 4.0.0 |
| Pruebas de integración | PostgreSQL 17 mediante Testcontainers |
| Producción | Railway y PostgreSQL 18.7 |
| CI | GitHub Actions |

El uso de PostgreSQL 17 en integración proporciona un entorno reproducible y aislado. Producción utiliza PostgreSQL 18.7; la compatibilidad del backup y del restore drill se valida con cliente y contenedor PostgreSQL 18.

## 3. Resultados automatizados

| Verificación | Resultado | Evidencia |
|---|---:|---|
| Pruebas Java | 163 ejecutadas, 163 aprobadas, 0 fallos, 0 errores, 0 omitidas | [CI 46231678372](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372) |
| Pruebas JavaScript | 22 ejecutadas, 22 aprobadas, 0 fallos | [CI 46231678372](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372) |
| Checks operativos estáticos | Aprobados | [CI 46231678372](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372) |
| Javadoc | Generado con doclint estricto; índice verificado; 775 archivos | [Job Javadoc](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372/job/141248636481) |
| CodeQL Java/Kotlin | Análisis completado; 1 hallazgo CSRF evaluado | [CodeQL 46231678322](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678322) |
| CodeQL JavaScript/TypeScript | Análisis completado; 0 hallazgos registrados | [CodeQL 46231678322](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678322) |
| Smoke JMeter público | 3 GET, 3 HTTP 200, 0 errores | `entrega/evidencias/operaciones/VALIDACION_OPERATIVA_2026-11-28.md` |
| Backup y restauración aislada | Backup 11 s; restore drill 1 s; job 54 s | [Run 46209330798](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46209330798) |

## 4. Cobertura funcional y no funcional

La suite automatizada cubre autenticación y autorización, respuestas 401 y 403, permisos por rol, ciclo de pedidos, ventas, notas de crédito, devoluciones, inventario, concurrencia, persistencia, migraciones, catálogo, exportaciones CSV/XLSX, sanitización de fórmulas, observabilidad y aislamiento de base de datos. Las pruebas de integración utilizan PostgreSQL real mediante Testcontainers; por tanto, las restricciones y transacciones no se simulan únicamente con mocks.

Las verificaciones no funcionales incluyen concurrencia para evitar sobreventa, límites de exportación, sanitización de contenido de hojas de cálculo, protección de Actuator, logs estructurados, correlación de solicitudes, health checks, smoke test HTTP y recuperabilidad técnica del backup.

## 5. Evaluación del hallazgo CSRF

CodeQL registra el hallazgo `java/spring-disabled-csrf-protection` en `SecurityConfig`. El hallazgo no fue ocultado ni suprimido. Se evaluó dentro del modelo de amenazas documentado en `minerva/docs/security/csrf-threat-model.md`.

La decisión actual es mantener CSRF deshabilitado porque la API es stateless, recibe JWT Bearer explícitamente en el encabezado `Authorization`, no utiliza cookies de autenticación y configura `SessionCreationPolicy.STATELESS`. Los controles compensatorios verificados incluyen:

- el login no emite `Set-Cookie`;
- una cookie `JSESSIONID` controlada por un atacante no autentica y recibe HTTP 401;
- una solicitud protegida con Bearer válido no depende de un token CSRF;
- CORS y permisos del backend limitan el acceso;
- el frontend conserva el token en `sessionStorage` y lo envía explícitamente.

Esta aceptación debe revisarse si se introducen cookies autenticadas, sesiones de servidor o endpoints que acepten credenciales implícitas del navegador. No corresponde presentar el resultado como “cero vulnerabilidades”; corresponde indicar un hallazgo conocido, analizado y aceptado con controles compensatorios.

## 6. Backup y restore drill

El workflow diario genera un `pg_dump` en formato custom con cliente PostgreSQL 18, exige TLS, calcula SHA-256, cifra mediante AES-256-CBC con PBKDF2 y publica únicamente el archivo cifrado, el hash y un reporte sanitizado. La restauración se ejecuta en PostgreSQL 18 efímero dentro del runner de GitHub Actions; producción nunca se utiliza como destino.

El run 46209330798 finalizó satisfactoriamente. El artefacto no contiene dump plano y la auditoría de logs no identificó URL PostgreSQL, contraseña ni variables sensibles. El restore drill demuestra recuperabilidad técnica del artefacto, pero sus tiempos no constituyen un RTO productivo. El RPO de 24 horas permanece como objetivo hasta contar con varias ejecuciones programadas consecutivas.

## 7. Limitaciones

- No existe ambiente staging equivalente a producción.
- No se ha ejecutado un failover de alta disponibilidad.
- El historial de disponibilidad todavía no demuestra un SLA.
- Las reglas Prometheus están versionadas, pero no existe evidencia de Prometheus/Alertmanager recolectando y notificando de forma continua.
- Code Scanning no está habilitado para el repositorio privado; CodeQL conserva SARIF como artefacto por 30 días.
- La suite automatizada no reemplaza la validación visual de las interfaces por rol.

## 8. Conclusión

La versión evaluada presenta evidencia reproducible de pruebas funcionales, integración, seguridad, observabilidad y continuidad. CI, CodeQL, Javadoc y restore drill finalizaron satisfactoriamente. El único hallazgo de análisis estático conocido se mantiene documentado como decisión de seguridad condicionada al modelo Bearer stateless. Las limitaciones declaradas deben conservarse en el informe final para evitar afirmar capacidades no demostradas.
