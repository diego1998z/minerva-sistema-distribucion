# Matriz de trazabilidad de requisitos y evidencias

| Requisito | Implementación principal | Evidencia reproducible | Figura prevista |
|---|---|---|---|
| Pruebas Java | `.github/workflows/ci.yml`; `minerva/src/test/java` | CI 46231678372: 163 aprobadas | `fig-ci-final.png` |
| Pruebas JavaScript | `.github/workflows/ci.yml`; `minerva/src/test/js` | CI 46231678372: 22 aprobadas | `fig-ci-final.png` |
| Seguridad y análisis estático | `.github/workflows/codeql.yml`; `SecurityConfig.java`; threat model CSRF | CodeQL 46231678322 | `fig-codeql-final.png`, `fig-codeql-csrf.png` |
| Despliegue cloud | `minerva/Dockerfile`; fuente GitHub conectada a Railway | Deployment Railway y health checks | `fig-railway-produccion.png` |
| Arquitectura | paquetes domain/application/infrastructure; puertos/adaptadores | `entrega/figuras/arquitectura_minerva.*` | diagrama propio |
| Acceso por roles | Spring Security, roles y permisos; frontend adaptativo | capturas ADMIN, ALMACENISTA, VENDEDOR y CLIENTE | Figuras 6–9 |
| Reportes CSV/XLSX | adaptadores de reportes; sanitización de fórmulas | pruebas automatizadas y archivos de demostración | Figura 10 |
| Salud operativa | `/livez`, `/readyz`; Actuator | liveness 46209319535; validación operativa | `fig-health-request-id.png` |
| Logs estructurados | `application.yaml`; `CorrelationIdFilter` | logs JSON y `X-Request-ID` productivo | `fig-logs-json.png` |
| Métricas | Micrometer; Prometheus; `BusinessMetricsFilter` | endpoint ADMIN y reglas versionadas | Figura 13 |
| Rendimiento | JMeter y `scripts/run-jmeter.ps1` | smoke 3/3 HTTP 200 | Figura 14 |
| Gestión de incidentes | plantilla GitHub Issue; runbooks | Issue 1, simulación académica cerrada | `fig-incidente-simulado.png` |
| Backup automatizado | `postgres-backup.yml`; `backup-postgres.ps1` | run 46209330798 | `fig-backup-restore.png` |
| Restauración aislada | PostgreSQL 18 efímero; `pg_restore --exit-on-error` | restore drill del run 46209330798 | `fig-backup-restore-drill.png` |
| Documentación técnica | Javadoc CI; runbooks | artifact Javadoc 15297684715 | Figura 18 |

Los números de figura son provisionales hasta ensamblar el documento final. Cada imagen debe conservar un pie, una fuente y una referencia desde el párrafo que interpreta la evidencia.
