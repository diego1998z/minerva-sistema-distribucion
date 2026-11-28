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

## Simulación académica de incidente

Se creó y cerró una simulación expresamente rotulada; no representa una caída
real:

- Issue: https://github.com/diego1998z/minerva-sistema-distribucion/issues/1
- Estado: cerrado.
- Resultado: probes saludables y smoke de solo lectura sin errores.

## Evidencia estructurada

Los datos sanitizados y legibles por máquina se conservan en
`operational-validation-2026-11-28.json` dentro de este mismo directorio.

