# Validación operativa controlada - 2026-11-28

## Alcance y seguridad

Esta evidencia corresponde a comprobaciones reales, de solo lectura, realizadas
el 28 de noviembre de 2026 entre las 14:56 y las 14:58 (America/Lima). No se
utilizaron credenciales, no se modificaron datos y no se generó carga
significativa. Los resultados no demuestran un SLA histórico.

- Repositorio evaluado: `diego1998z/minerva-sistema-distribucion`.
- Commit de referencia inicial: `a3b0951e5ff1e498cab61ac8f129cda85d22ab74`.
- Servicio consultado: `https://backend-production-48c8.up.railway.app`.
- JMeter: Apache JMeter 5.6.3.
- Perfil: `public-smoke`, 1 usuario y 1 iteración.

## Workflow de liveness

Se ejecutó manualmente `Production liveness check` sobre `main`. El run terminó
correctamente:

- Run: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46183771231
- Conclusión: `success`.
- Hora de finalización: 2026-11-28 19:56:46 UTC.

## Comprobaciones directas de salud

| Fecha UTC | Método | Endpoint | HTTP | Respuesta | Duración observada |
|---|---|---|---:|---|---:|
| 2026-11-28 19:58:10 | GET | `/livez` | 200 | `{"status":"UP"}` | 969 ms |
| 2026-11-28 19:58:11 | GET | `/readyz` | 200 | `{"status":"UP"}` | 542 ms |

El despliegue consultado no devolvió `X-Request-ID` en estas respuestas. Esto no
impide validar los probes, pero debe comprobarse nuevamente después de desplegar
el commit que incorpora `CorrelationIdFilter`.

## Smoke público con JMeter

El plan revisado contiene exclusivamente `GET /`, `GET /livez` y
`GET /readyz`. El wrapper bloquea perfiles autenticados remotos, exige confirmar
el host y limita el smoke remoto a 1 usuario, 1 iteración y 30 segundos.

| Muestra | HTTP | Tiempo | Latencia | Resultado |
|---|---:|---:|---:|---|
| `GET /` | 200 | 784 ms | 780 ms | correcto |
| `GET /livez` | 200 | 323 ms | 322 ms | correcto |
| `GET /readyz` | 200 | 325 ms | 325 ms | correcto |

Resumen real: 3 muestras, 0 errores, promedio 477,33 ms, mínimo 323 ms y máximo
784 ms. Es una comprobación funcional mínima; no representa una prueba de carga
ni permite declarar capacidad máxima.

## Configuración operativa de GitHub

La inspección de nombres no encontró secrets, variables ni environments
configurados en el repositorio. Por esa razón **no se ejecutó** el workflow de
backup. Antes de hacerlo se requieren, como mínimo, los nombres:

- `RAILWAY_DATABASE_PUBLIC_URL`;
- `BACKUP_ENCRYPTION_PASSWORD`.

No se consultó ni registró ningún valor sensible.

## Backup cifrado y proxy permanente

Posteriormente se ejecutó manualmente `PostgreSQL backup` sobre `main`:

- Run: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46206610942
- Conclusión: `success`.
- Artefacto: `minerva-postgres-46206610942`, 82.281 bytes, retención 14 días.
- Contenido auditado: un `*.dump.enc`, un `*.sha256`, ningún dump plano.
- Integridad: SHA-256 coincidente y sobre cifrado OpenSSL `Salted__` válido.
- Logs: no se encontraron marcadores de URL PostgreSQL, `PGPASSWORD` ni
  asignaciones de las variables sensibles revisadas.

Esa ejecución utilizó un proxy anterior. Por decisión posterior del usuario, el
proxy PostgreSQL queda permanente en `centerbeam.proxy.rlwy.net:17980 -> 5432`.
El host y los puertos no son credenciales; la URL completa no se documenta. El
backup diario establece un RPO objetivo de 24 horas y puede generar egress
facturable; no se declara costo cero ni RPO cumplido hasta observar ciclos
programados suficientes.

## Restore drill aislado y automatizado

Después de configurar el secret del proxy permanente, se ejecutó nuevamente el
workflow con verificación de restauración en un PostgreSQL 18 efímero local al
runner:

- Run: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46209330798
- Commit: `29f7aaef005b5862a216725cfac5d8210a72acb7`.
- CI del commit: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46208793697 (`success`).
- CodeQL del commit: https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46208793738 (`success`).
- Conclusión: `success`; job completo: 54 segundos.
- Backup: 11 segundos; verificación de restauración: 1 segundo.
- Artefacto: `minerva-postgres-46209330798`, 82.635 bytes, retención 14 días.
- Contenido auditado: un `*.dump.enc`, un `*.sha256`, un
  `restore-verification.json` y ningún dump plano.
- Integridad: SHA-256 coincidente y sobre cifrado OpenSSL `Salted__` válido.
- Restore: hash verificado, `pg_restore` finalizado y estructura esperada
  presente; el reporte declara destino aislado y ningún intento productivo.
- Logs: no se encontraron marcadores `postgresql://`, `postgres://`,
  `PGPASSWORD=`, `BACKUP_DATABASE_URL=` ni `RAILWAY_DATABASE_PUBLIC_URL=`.

La restauración se realizó exclusivamente contra el service container del
runner. No se conectó Railway como destino y no se publicaron filas ni conteos
de negocio. Los 1 segundo observados miden el drill técnico de esa ejecución,
**no un RTO productivo**.

## Simulación académica de incidente

Se creó y cerró una simulación expresamente rotulada; no representa una caída
real:

- Issue: https://github.com/diego1998z/minerva-sistema-distribucion/issues/1
- Estado: cerrado.
- Resultado: probes saludables y smoke de solo lectura sin errores.

## Evidencia estructurada

Los datos sanitizados y legibles por máquina se conservan en
`operational-validation-2026-11-28.json` dentro de este mismo directorio.

## Revalidación posterior al despliegue

La configuración y las comprobaciones siguientes fueron verificadas el 28 de
noviembre de 2026 después de publicar el cambio de correlación:

- Fuente productiva: `diego1998z/minerva-sistema-distribucion@main`.
- Deployment exitoso: `4fba9694-8411-4ffe-b707-a8c96659086b`.
- Base productiva: PostgreSQL 18.7.
- Railway: Root Directory `/minerva`, healthcheck `/livez`, timeout 120 s y
  reinicio `ON_FAILURE` con máximo 3 reintentos.
- `GET /livez`: HTTP 200, `X-Request-ID`
  `43b83f33-be4a-47b6-97c8-a798dea866da`.
- `GET /readyz`: HTTP 200, `X-Request-ID`
  `7b393fca-d2a4-46d0-a317-ce5c93db02cd`.
- Los logs Railway confirmaron JSON estructurado con los atributos técnicos
  `@timestamp`, `logger_name`, `thread_name` y `level_value`; no se copiaron
  mensajes, tokens, credenciales ni valores de configuración.

Esta revalidación supera la observación histórica anterior en la que las
respuestas todavía no incluían `X-Request-ID`; el dato original se conserva para
mantener trazabilidad. El primer intento de despliegue falló porque Railway
analizó la raíz del repositorio. Configurar `/minerva` como directorio raíz
permitió detectar el módulo y su `Dockerfile` correctos.

