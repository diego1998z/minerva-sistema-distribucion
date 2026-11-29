# Manifiesto de evidencias visuales reales

Fecha de captura y verificación: **2026-11-29** (America/Lima).

Estas figuras provienen de ejecuciones reales del repositorio, del entorno productivo autenticado en Railway, de respuestas HTTPS observadas o de artifacts descargados. No se incluyeron contraseñas, tokens, cookies, cadenas de conexión ni datos personales.

| Archivo | Fuente verificable | Qué demuestra | Sanitización / observaciones |
|---|---|---|---|
| `arquitectura_minerva.svg` / `.png` / `.pdf` | Código, workflows y configuración versionados | Arquitectura hexagonal, MVC, DAO/JPA, SOLID, seguridad, observabilidad, Railway y continuidad. | Diagrama de elaboración propia; no contiene datos productivos ni credenciales. |
| `fig-ci-final.png` | [GitHub Actions, CI run 46231678372](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372) | Estado `Success` de `test`, `frontend-tests`, `javadoc` y `operations-static-checks`. | Se recortó la barra de direcciones; no hay secretos. |
| `fig-codeql-final.png` | [GitHub Actions, CodeQL run 46231678322](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678322) | Finalización de los análisis Java/Kotlin y JavaScript/TypeScript. | Conserva las advertencias reales: el repositorio privado no permite cargar la base al panel de Code Scanning; el análisis sí produjo SARIF. |
| `fig-codeql-artifacts.png` | [Artifacts del mismo run CodeQL](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678322) | Existencia de los dos artifacts SARIF (Java/Kotlin y JavaScript/TypeScript). | Barra de direcciones recortada; digests visibles solo como identificadores de integridad. |
| `fig-codeql-csrf.png` | Artifact `codeql-java-kotlin-*`, `java.sarif`, run 46231678322 | Hallazgo real `java/spring-disabled-csrf-protection`, mensaje, archivo y línea 49; incluye SHA-256 del SARIF. | Composición legible desde el SARIF descargado; no muestra código fuente ni credenciales. |
| `fig-railway-produccion.png` | Railway, proyecto autenticado **Minerva**, ambiente `production` | Backend y PostgreSQL `Online`, conectados y con volumen persistente. | Se recortó la URL con el identificador del proyecto; no se abrieron variables ni credenciales. |
| `fig-health-request-id.png` | `curl -i` real contra `/livez` y `/readyz` del backend productivo, 06:19 | Ambos endpoints respondieron HTTP 200, `status: UP` y `x-request-id` distintos. | Se omitieron hostname y cabeceras de infraestructura innecesarias; no hay secretos. |
| `fig-logs-json.png` | Railway Logs, ambiente `production`, rango “Last day” | Logs estructurados con `@timestamp`, `logger_name`, `thread_name` y `level_value`, además del arranque del backend. | Barra de direcciones recortada; no aparecen tokens ni contraseñas. La URL JDBC visible usa únicamente el host interno y nombre de base, sin credenciales. |
| `fig-backup-restore.png` | [GitHub Actions, PostgreSQL backup run 46209330798](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46209330798) | Run exitoso y presencia de un artifact. | Barra de direcciones recortada; no hay secretos. |
| `fig-backup-restore-drill.png` | API de GitHub Actions del mismo run y metadata del artifact | Éxito de backup cifrado, restauración/verificación en PostgreSQL aislado, eliminación de texto plano y subida de artifact; nombre, tamaño y digest. | Composición desde JSON real descargado; no incluye el contenido del backup ni credenciales. |
| `fig-incidente-simulado.png` | [GitHub Issue #1](https://github.com/diego1998z/minerva-sistema-distribucion/issues/1) | Ticket cerrado (`Done`), rotulado `incident`, identificado explícitamente como simulación académica y con diagnóstico. | Barra de direcciones recortada; sin datos personales ni secretos. |

## Evidencias manuales pendientes

No se inventaron capturas cuando no hubo una sesión legítima disponible. Quedan pendientes:

1. **Prometheus autenticado como ADMIN:** captura de `/actuator/prometheus` o del tablero correspondiente, usando una cuenta ADMIN controlada y ocultando el token/credenciales.
2. **Interfaces por roles:** capturas de sesiones legítimas para `ADMIN`, `ALMACENISTA`, `VENDEDOR` y `CLIENTE`, ocultando nombres, correos, tokens y cualquier dato de negocio real.

Hasta disponer de esas cuentas, las dos evidencias anteriores deben figurar como pendientes y no como implementadas visualmente.
