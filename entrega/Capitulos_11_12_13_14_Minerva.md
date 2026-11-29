# 11. CAPÍTULO XI: GESTIÓN DE OPERACIONES E INCIDENTES

La gestión operativa de Minerva busca mantener disponibles los procesos de clientes, productos, pedidos, ventas e inventario y, cuando ocurre una interrupción, restablecerlos de manera controlada y trazable. El proceso combina reportes humanos, comprobaciones de salud, métricas, logs estructurados y evidencia versionada. Los tiempos que se presentan en este capítulo son objetivos de atención; no se consideran resultados históricos hasta disponer de una muestra suficiente de incidentes reales cerrados.

## 11.1. Proceso de gestión de incidentes

### 11.1.1. Detección y registro

Un incidente puede originarse por una notificación de un usuario, una respuesta anómala de `/livez` o `/readyz`, un error registrado por la aplicación, una degradación observada en métricas o un fallo de un workflow. El responsable de guardia registra el evento mediante la plantilla de GitHub Issues, elimina credenciales o datos personales de la evidencia y anota como mínimo: fecha y hora, servicio afectado, impacto, prioridad preliminar, responsable, acciones realizadas y criterio de cierre.

La plantilla versionada en `.github/ISSUE_TEMPLATE/incident.yml` evita que el registro dependa de texto libre. Las solicitudes que impliquen cambios de configuración o despliegue también generan una RFC conforme al proceso del capítulo VIII.

### 11.1.2. Clasificación y objetivos

| Prioridad | Criterio de impacto | Ejemplos en Minerva | Respuesta objetivo | Restauración objetivo |
|---|---|---|---:|---:|
| P1 crítica | Interrupción total o riesgo grave para la integridad de datos | Backend inaccesible, PostgreSQL no disponible, corrupción confirmada | 15 min | 2 h |
| P2 alta | Una operación esencial no puede completarse para varios usuarios | Pedidos no confirmables, inconsistencia generalizada de inventario, autenticación indisponible | 30 min | 4 h |
| P3 media | Degradación parcial con alternativa temporal | Reportes lentos, error aislado de una pantalla, exportación no disponible | 2 h | 8 h |
| P4 baja | Incidencia menor sin interrupción operativa | Texto incorrecto, problema visual o ajuste de usabilidad | 4 h | 24 h |

La prioridad se determina combinando impacto y urgencia. Una falla técnica no se clasifica automáticamente como P1: debe demostrarse que afecta la disponibilidad, la integridad o una operación crítica. Los objetivos no deben confundirse con un SLA demostrado.

### 11.1.3. Flujo de atención

1. **Detectar y confirmar.** Reproducir el síntoma y consultar salud, logs, métricas y último despliegue.
2. **Registrar.** Abrir el ticket con evidencia saneada y una línea de tiempo inicial.
3. **Clasificar y asignar.** Definir prioridad, componente y responsable técnico.
4. **Contener.** Limitar temporalmente operaciones cuando exista riesgo para la información.
5. **Diagnosticar.** Correlacionar el `requestId`, revisar cambios recientes, PostgreSQL y dependencias.
6. **Resolver o recuperar.** Aplicar una corrección, revertir una configuración o ejecutar el procedimiento de recuperación autorizado.
7. **Validar.** Comprobar autenticación, catálogo, pedidos, inventario, ventas y endpoints de salud según el alcance.
8. **Comunicar y cerrar.** Registrar solución, evidencias, tiempos y conformidad.
9. **Aprender.** Los P1 y los incidentes recurrentes requieren causa raíz y una acción preventiva.

### 11.1.4. Roles y responsabilidades

| Rol | Responsabilidad principal |
|---|---|
| Usuario o área solicitante | Reportar el síntoma y validar la recuperación funcional |
| Administrador de Minerva | Registrar, priorizar, coordinar, comunicar y cerrar el incidente |
| Responsable backend | Diagnosticar Spring Boot, seguridad, reglas de negocio y API REST |
| Responsable de datos | Revisar PostgreSQL, Flyway, integridad, backup y restauración |
| Responsable de infraestructura | Revisar Railway, GitHub Actions, variables, contenedor y disponibilidad |
| Líder del proyecto | Aprobar acciones de alto riesgo y dar seguimiento a indicadores y mejoras |

En un equipo pequeño una persona puede asumir más de un rol, pero el ticket debe identificar quién tomó cada decisión relevante.

### 11.1.5. Indicadores

| Indicador | Cálculo | Uso |
|---|---|---|
| MTTA | Promedio entre detección y primera atención | Evalúa capacidad de respuesta |
| MTTR | Promedio entre detección y restauración | Evalúa recuperación del servicio |
| Cumplimiento del objetivo | Tickets cerrados dentro del objetivo / tickets cerrados x 100 | Compara la atención con la prioridad |
| Reincidencia | Incidentes repetidos / incidentes cerrados x 100 | Identifica correcciones incompletas |
| Backlog | Incidentes abiertos al cierre del periodo | Controla acumulación de trabajo |

Los indicadores se calcularán únicamente con marcas de tiempo verificables. La simulación académica presentada a continuación demuestra el flujo, pero no forma una serie histórica válida para calcular MTTA, MTTR o SLA.

## 11.2. Evidencias de atención y herramientas

### 11.2.1. Herramientas operativas

| Herramienta | Uso comprobable | Evidencia |
|---|---|---|
| GitHub Issues | Registro, asignación y cierre de incidentes | Plantilla versionada e Issue 1 cerrado |
| Spring Boot Actuator | Salud y exposición de métricas | `/livez`, `/readyz`, `/actuator/prometheus` |
| Micrometer y Prometheus | Métricas HTTP y de operaciones de negocio | Configuración y reglas versionadas |
| Logs JSON y `X-Request-ID` | Diagnóstico y correlación de solicitudes | Capturas productivas saneadas |
| GitHub Actions | CI, CodeQL, liveness, backup y restore drill | Runs exitosos conservados como evidencia |
| Apache JMeter | Smoke test público y escenarios controlados | Planes JMX y resumen real 3/3 HTTP 200 |
| Railway | Despliegue, salud, logs y PostgreSQL | Servicios productivos `Online` |

### 11.2.2. Simulación académica del flujo

El Issue 1 fue creado y cerrado como **simulación académica**, no como una caída real. El registro contiene prioridad, impacto, diagnóstico, resolución y validación. Esta distinción evita presentar un ejercicio como historial productivo.

![Ticket de incidente simulado y cerrado](figuras/fig-incidente-simulado.png)

**Figura 11.1.** Simulación académica del proceso de gestión de incidentes en GitHub Issues. Fuente: repositorio Minerva, 29 de noviembre de 2026.

### 11.2.3. Evidencia de diagnóstico

Los endpoints productivos responden HTTP 200 y devuelven identificadores distintos por solicitud. El valor permite relacionar una respuesta con los logs sin registrar tokens, contraseñas o cuerpos sensibles.

![Liveness, readiness y correlación productiva](figuras/fig-health-request-id.png)

**Figura 11.2.** Respuestas reales de `/livez` y `/readyz` con `X-Request-ID`. Fuente: entorno productivo Railway, 29 de noviembre de 2026.

## 11.3. Limitaciones y criterio de mejora

La evidencia actual demuestra que el proceso y las herramientas existen, pero no acredita un historial operativo prolongado. Para madurar esta práctica se deben registrar incidentes reales, revisar mensualmente MTTA/MTTR y mantener las evidencias fuera de los periodos de expiración de GitHub Actions.

# 12. CAPÍTULO XII: MONITOREO Y GESTIÓN DE EVENTOS

El monitoreo de Minerva combina disponibilidad, rendimiento, seguridad y señales de negocio. Su finalidad es detectar degradaciones antes de que se conviertan en incidentes y proporcionar información suficiente para diagnosticar sin exponer datos sensibles.

## 12.1. Estrategia de monitoreo

### 12.1.1. Capas observadas

| Capa | Señales | Mecanismo implementado |
|---|---|---|
| Aplicación | Respuestas HTTP, latencia, errores y JVM | Actuator, Micrometer y logs JSON |
| Dependencias | Disponibilidad de PostgreSQL | Readiness y pool de conexiones |
| Infraestructura | Estado del despliegue, CPU, memoria y red | Railway y healthcheck `/livez` |
| Negocio | Pedidos, cancelaciones, estados y exportaciones | Contadores y temporizadores de baja cardinalidad |
| Seguridad | Autenticación rechazada, 401/403 y accesos administrativos | Spring Security, CodeQL y logs saneados |
| Continuidad | Éxito de backup y restore drill | GitHub Actions y artefactos cifrados |

### 12.1.2. Salud y despliegue

`/livez` confirma que el proceso está activo. `/readyz` comprueba que la aplicación se encuentra preparada para atender solicitudes y que sus dependencias esenciales están disponibles, sin revelar detalles internos. El acceso a `/actuator/**`, incluido Prometheus, requiere rol ADMIN, mientras que los dos probes permanecen públicos para Railway y el monitor externo.

![Servicios productivos en Railway](figuras/fig-railway-produccion.png)

**Figura 12.1.** Backend y PostgreSQL en estado `Online` en Railway. La captura omite variables y credenciales.

![Endpoints de salud y correlación](figuras/fig-health-request-id.png)

**Figura 12.2.** Validación HTTP 200 de liveness y readiness con identificadores de solicitud.

### 12.1.3. Métricas y umbrales

Minerva expone métricas técnicas estándar de Spring Boot y métricas propias de baja cardinalidad para creación y cancelación de pedidos de cliente; confirmación, preparación, despacho, cancelación y entrega de pedidos internos; y exportaciones de inventario. Las etiquetas se limitan a operación y resultado (`success`, `rejected`, `server_error`) para evitar crecimiento no controlado de series.

| Indicador | Normal | Advertencia | Crítico o acción |
|---|---|---|---|
| Latencia HTTP p95 | < 2 s | 2 a 3 s durante 5 min | > 3 s durante 5 min; revisar consultas, recursos y red |
| Respuestas 5xx | <= 1 % | > 1 % durante 5 min | Crecimiento sostenido; abrir incidente |
| Liveness | HTTP 200 | Fallos intermitentes | Sin respuesta; escalar según impacto |
| Readiness | `UP` | Fallos intermitentes | `DOWN`; revisar PostgreSQL y dependencias |
| CPU | < 80 % | >= 80 % durante 5 min | Saturación sostenida; analizar capacidad |
| Memoria | < 85 % | >= 85 % durante 5 min | Riesgo de agotamiento; revisar heap y carga |
| Operación crítica | Sin 5xx | Rechazos funcionales crecientes | 5xx sostenidos; correlacionar por `requestId` |
| Inventario | Sin diferencias | Diferencia bajo investigación | Stock negativo o descuento duplicado |

Los valores son umbrales iniciales. Deben recalibrarse cuando exista una línea base representativa. Las reglas reproducibles están en `ops/prometheus/alerts.yml`; no se presentan como alertas activas porque el proyecto no incluye un servidor Prometheus, Grafana ni Alertmanager conectado de forma permanente.

### 12.1.4. Plan de monitoreo

| Actividad | Frecuencia | Responsable | Evidencia |
|---|---|---|---|
| Comprobación externa de `/livez` | Cada 30 min | Infraestructura | Workflow `Production liveness check` |
| Revisión de `/readyz` | Despliegues e incidentes | Administrador | Respuesta saneada del endpoint |
| Revisión de logs y 5xx | Diaria y ante fallos | Backend/soporte | Railway Logs y `requestId` |
| Revisión de métricas | Semanal | Equipo técnico | Endpoint Prometheus ADMIN |
| Análisis de capacidad | Mensual | Líder técnico | Tendencias de CPU, memoria y latencia |
| Smoke test | Antes de cambios relevantes | Pruebas | JMeter y resumen versionado |
| Revisión de backup | Diaria | Responsable de datos | Run y artifact cifrado |
| Restore drill aislado | En cada backup y revisión trimestral | Responsable de datos | Reporte de verificación |

## 12.2. Gestión de eventos y logs

### 12.2.1. Política por nivel

La severidad expresa el impacto técnico del evento y determina la respuesta operativa. No equivale por sí sola a la prioridad del incidente: un `ERROR` aislado puede permanecer como diagnóstico P3, mientras que varios `WARN` correlacionados pueden revelar una degradación P2. La decisión considera recurrencia, alcance, operación afectada, estado de `/readyz` y riesgo para los datos.

| Nivel | Cuándo se usa | Ejemplos verificables en Minerva | Acción inmediata | Escalamiento y seguimiento |
|---|---|---|---|---|
| DEBUG | Diagnóstico detallado y temporal del flujo interno, sin registrar credenciales ni identidades directas | Solicitud sin token Bearer; token expirado o inválido; validación de JWT por método y ruta; seguimiento mediante `requestId` | Habilitarlo solo durante una investigación controlada; filtrar por tiempo, logger, `requestId`, método y ruta; reproducir el caso y deshabilitar el detalle al terminar | No abre un incidente por sí solo. Se asocia al ticket si explica un `WARN` o `ERROR`; se escala cuando evidencia repetición, abuso o una falla funcional |
| INFO | Inicio, finalización o resultado esperado de una operación relevante | Inicio de la aplicación; solicitud autenticada por método y ruta; bootstrap omitido o completado; exportación de inventario `STARTED` o `SUCCESS` con duración y filas | Conservar la traza, verificar `outcome` y `durationMs`, y reconstruir la secuencia normal | Se registra P4 o mejora si aparece una anomalía recurrente de rendimiento; no es incidente cuando confirma comportamiento normal |
| WARN | Condición controlada que no detuvo todo el servicio, pero puede anticipar degradación o inconsistencia | Conflicto de integridad HTTP 409; conflictos repetidos de concurrencia; readiness intermitente; rechazos repetidos de la misma operación | Correlacionar por `requestId`; cuantificar frecuencia y alcance; revisar PostgreSQL, concurrencia, último despliegue y reglas de negocio | P3 cuando se repite o afecta una función aislada; P2 cuando afecta a varios usuarios, bloquea una operación principal o precede a fallos de disponibilidad |
| ERROR | Falla inesperada, respuesta 5xx o imposibilidad de completar una operación | Excepción no controlada con tipo y traza saneada; exportación con `outcome=FAILED`; fallo de dependencia; error durante una operación crítica | Correlacionar, revisar la traza saneada, `/livez`, `/readyz`, PostgreSQL y despliegue; contener el impacto; registrar ticket y responsable | P3 si es aislado y recuperable; P2 si 5xx supera 1 % por 5 minutos o una función principal queda inutilizable; P1 ante caída total, corrupción/pérdida de datos o compromiso de seguridad |

**Acciones específicas por nivel.**

- **DEBUG:** el responsable backend reproduce el caso en una ventana controlada, busca los eventos con el mismo `requestId` y compara método, ruta, resultado y momento. No se copian JWT, cabeceras `Authorization`, cuerpos, nombres de usuario ni parámetros sensibles. La evidencia útil se adjunta saneada al ticket y el detalle se desactiva al concluir.
- **INFO:** soporte o backend reconstruye la operación esperada y confirma inicio, resultado y duración. Un `INFO` se usa como evidencia de trazabilidad, no como alarma automática. Una duración fuera del umbral se registra como tendencia y se revisa junto con las métricas.
- **WARN:** soporte determina si el evento es único o recurrente. Ante repetición, crea o vincula un ticket, identifica el componente y solicita revisión a backend o datos. Recurrencia, alcance y operación afectada determinan P3 o P2.
- **ERROR:** el administrador o backend abre o actualiza el incidente, conserva `requestId`, timestamp, logger, tipo de excepción y health checks, y aplica contención. Después de la corrección valida la operación y los probes. Los P1 y P2 requieren causa raíz y acción preventiva.

**Reglas transversales del registro.**

Todo evento JSON debe conservar, cuando corresponda, `@timestamp`, `level`, `logger_name`, `thread_name`, mensaje, `requestId`, método, ruta, `outcome` y `durationMs`. Los identificadores técnicos pseudonimizados, como `exportId` o una referencia interna del actor, se limitan a auditoría autorizada y no sustituyen nombres, correos o documentos personales.

Está prohibido registrar contraseñas, JWT, cabeceras `Authorization`, secretos, cadenas o URLs de conexión, cuerpos de autenticación, números de documento, teléfonos, correos y parámetros sensibles. Las excepciones inesperadas conservan tipos y frames mediante una traza saneada, sin copiar mensajes que puedan contener secretos.

La retención operativa actual depende del plan de la plataforma. Como política objetivo, `DEBUG` se conservará solo durante la investigación y por un máximo de 72 horas; `INFO`, 30 días; y `WARN`/`ERROR`, 90 días cuando exista almacenamiento centralizado. Hasta implementar esa retención, las evidencias académicas se exportan saneadas y versionadas, sin presentarlas como un repositorio histórico completo.

**Matriz evento a acción.**

| Patrón observado | Prioridad inicial | Responsable | Acción y evidencia mínima |
|---|---|---|---|
| Token inválido aislado con HTTP 401 esperado | Sin incidente | Soporte/backend | Confirmar que no hubo autenticación; conservar ruta, hora y `requestId` solo si forma parte de una investigación |
| Conflicto de integridad HTTP 409 repetido | P3 | Backend y datos | Revisar reglas y concurrencia; adjuntar frecuencia, rutas, `requestId` y validación |
| `/readyz` falla de forma intermitente y se recupera | P3 | Infraestructura/datos | Revisar conexiones y logs PostgreSQL; comprobar recuperación y observar recurrencia |
| Dos comprobaciones consecutivas fallan o una operación principal queda bloqueada | P2 | Administrador, backend e infraestructura | Contener, abrir incidente, revisar último despliegue y dependencia; validar probes y función afectada |
| Error 5xx aislado y recuperable | P3 | Backend | Analizar traza saneada y correlación; reproducir, corregir y validar |
| Tasa de 5xx mayor a 1 % durante 5 minutos | P2 | Backend e infraestructura | Escalar, revisar saturación/dependencias, contener y documentar recuperación |
| Servicio inaccesible, pérdida/corrupción de datos o compromiso de seguridad | P1 | Líder, infraestructura, backend y datos | Activar continuidad, limitar operaciones, recuperar, comunicar y realizar causa raíz |

**Flujo operativo del evento.**

| Paso | Actividad | Responsable principal | Evidencia de salida |
|---|---|---|---|
| 1. Detección | Recibir reporte o detectar mediante health checks, métricas o logs | Usuario, soporte o infraestructura | Hora, componente, síntoma y fuente |
| 2. Clasificación | Asignar nivel, impacto, urgencia y prioridad P1-P4 | Administrador o soporte | Ticket o registro inicial |
| 3. Correlación | Buscar por `requestId`, timestamp, logger, ruta y despliegue | Backend e infraestructura | Logs saneados, health checks y commit/deployment |
| 4. Contención y resolución | Limitar impacto y aplicar corrección, configuración o recuperación | Responsable técnico | Acciones ejecutadas y resultado |
| 5. Validación | Probar la función, `/livez`, `/readyz` e integridad cuando corresponda | Técnico y usuario validador | Prueba y conformidad |
| 6. Cierre y mejora | Documentar tiempos, causa, solución y acción preventiva | Administrador y líder | Ticket cerrado; RCA para P1/P2 o recurrencias |

### 12.2.2. Estructura y correlación

Spring Boot emite logs JSON con `@timestamp`, nivel, logger, hilo y mensaje. El filtro de correlación valida un `X-Request-ID` recibido o genera un UUID seguro; lo incorpora al MDC durante la solicitud y lo devuelve en la respuesta. La aplicación no registra `Authorization`, contraseñas, secretos, cadenas de conexión, cuerpos ni query strings sensibles. Las excepciones inesperadas se representan mediante una traza saneada que conserva tipos y frames sin copiar mensajes potencialmente secretos.

![Logs JSON estructurados en Railway](figuras/fig-logs-json.png)

**Figura 12.3.** Logs productivos estructurados con campos de tiempo, logger, hilo y nivel. La evidencia fue saneada.

### 12.2.3. Seguridad de métricas

Los probes públicos no exponen detalles. `/actuator/prometheus` requiere una cuenta ADMIN y la configuración cuenta con pruebas de integración para 401, 403 y acceso autorizado. No se incluye una captura del contenido administrativo porque no se dispuso de una sesión legítima durante la preparación del informe; la ausencia de esa figura no se sustituye por una imagen fabricada. La implementación y sus pruebas permanecen trazadas en el anexo técnico.

## 12.3. Evaluación del monitoreo

Las ejecuciones de liveness, las respuestas productivas, los logs JSON, las métricas versionadas y el smoke test demuestran una base de observabilidad funcional. Una sonda puntual no prueba por sí sola disponibilidad histórica ni SLA. Para ese fin se requiere conservar series temporales y activar el sistema de alertas preparado.

# 13. CAPÍTULO XIII: CONTINUIDAD DEL SERVICIO Y RESILIENCIA

## 13.1. Plan de recuperación ante desastres

El plan cubre la aplicación Spring Boot, PostgreSQL 18.7, migraciones Flyway, variables de configuración, repositorio, workflows y respaldos. Su objetivo es restaurar una versión consistente sin convertir una acción de recuperación en una nueva pérdida de datos.

### 13.1.1. Escenarios y respuesta

| Escenario | Impacto | Respuesta inicial |
|---|---|---|
| Backend Railway inaccesible | Alto | Verificar salud, logs, dominio y último despliegue |
| PostgreSQL no disponible | Alto | Suspender escrituras y comprobar readiness, volumen y servicio |
| Despliegue defectuoso | Alto | Identificar commit, recuperar una versión estable y validar |
| Migración defectuosa | Alto | No editar migraciones aplicadas; crear una corrección compatible |
| Eliminación o corrupción de datos | Crítico | Aislar el sistema, preservar evidencia y restaurar un backup validado |
| Secreto comprometido | Crítico | Rotar credencial, revocar acceso y revisar logs |
| Error de configuración | Medio/alto | Corregir variable, redesplegar y validar probes |
| Fallo del backup | Alto para continuidad | Conservar el último respaldo válido, corregir el workflow y repetir |

### 13.1.2. Objetivos y responsabilidades

- **RPO objetivo:** hasta 24 horas, derivado del backup diario.
- **RTO objetivo:** 2 horas para un evento P1, sujeto a un ejercicio productivo controlado.

El RPO solo podrá considerarse demostrado después de observar ciclos programados consecutivos. El RTO no se deduce de la restauración efímera del runner; requiere medir detección, decisión, aprovisionamiento, restauración, validación y comunicación en un entorno representativo.

El administrador declara el desastre y coordina la comunicación; infraestructura recupera el servicio; datos valida el backup y la restauración; backend comprueba migraciones y reglas; el usuario responsable confirma las operaciones críticas.

### 13.1.3. Procedimiento de recuperación

1. Confirmar la falla con `/livez`, `/readyz`, logs y Railway.
2. Declarar prioridad, alcance y responsables.
3. Contener escrituras si existe riesgo para los datos.
4. Preservar logs, commit, despliegue y evidencia de la línea de tiempo.
5. Elegir recuperación de aplicación o restauración de datos según la causa.
6. Verificar hash y descifrar el backup solo en un entorno controlado.
7. Restaurar primero en una base aislada y validar Flyway, tablas y permisos.
8. Autorizar el cambio productivo mediante RFC y plan de retorno.
9. Validar autenticación, productos, pedidos, inventario, ventas, reportes y probes.
10. Comunicar la recuperación, cerrar el incidente y registrar causa raíz.

## 13.2. Backup automatizado y restauración

### 13.2.1. Política implementada

| Control | Implementación verificada |
|---|---|
| Frecuencia | Diaria mediante GitHub Actions y ejecución manual |
| Motor | `pg_dump` de PostgreSQL 18 en formato custom |
| Transporte | TLS obligatorio mediante `sslmode=require` |
| Confidencialidad | AES-256-CBC con PBKDF2-SHA256 y secreto de GitHub |
| Integridad | SHA-256 separado y verificado antes de restaurar |
| Retención | Artifact cifrado durante 14 días |
| Evidencia | Run, artifact, digest y reporte saneado |
| Restauración de prueba | PostgreSQL 18 efímero, `pg_restore --exit-on-error` y validación estructural |
| Limpieza | Eliminación obligatoria del dump plano temporal |

La conexión se realiza por un TCP Proxy permanente autorizado para la entrega académica. La URL completa se conserva únicamente como GitHub Actions secret. Este diseño simplifica el backup externo, pero aumenta la superficie de red y puede producir egress facturable; por ello se recomienda retirar el proxy cuando deje de ser necesario o sustituirlo por backups administrados.

### 13.2.2. Evidencia del backup y restore drill

![Ejecución real de backup y artifact](figuras/fig-backup-restore.png)

**Figura 13.1.** Workflow real de backup finalizado correctamente y artifact cifrado publicado.

![Verificación aislada de restauración](figuras/fig-backup-restore-drill.png)

**Figura 13.2.** Evidencia saneada de cifrado, hash, restauración en PostgreSQL efímero y limpieza del texto plano.

La ejecución 46209330798 registró 11 segundos para generar el backup, 1 segundo para el restore drill aislado y 54 segundos para el job completo. Estos tiempos demuestran que el artefacto es técnicamente recuperable, pero no representan el RTO productivo. La ejecución separada 46208479484 verificó además el secret de conexión y la extracción mediante el proxy autorizado.

### 13.2.3. Guardas de restauración

El script de restauración exige hash válido, confirmación explícita `RESTORE base@host`, destino vacío y declaración adicional para hosts remotos. Solo admite entornos `local`, `test` o `staging` y rechaza hosts que aparentan ser Railway o producción. Estas guardas reducen el riesgo de sobrescribir datos activos.

## 13.3. Resiliencia y brechas declaradas

| Mecanismo | Estado |
|---|---|
| Docker multi-stage y usuario no root | Implementado |
| Healthcheck y reinicio por fallo | Implementado |
| CI, CodeQL y despliegue desde `main` | Implementado |
| Backup diario y restore drill | Implementado y verificado |
| Rollback manual de una versión estable | Disponible como procedimiento |
| Múltiples réplicas del backend | No demostrado |
| Alta disponibilidad de PostgreSQL y failover | No implementado |
| Point-in-time recovery administrado | No habilitado |
| Rollback automático | No implementado |

Una instancia con reinicio automático no constituye alta disponibilidad. La decisión de añadir réplicas, failover o PITR debe considerar demanda, costo y criticidad, y debe probarse antes de describirse como control efectivo.

# 14. CAPÍTULO XIV: CONCLUSIONES Y RECOMENDACIONES

## 14.1. Conclusiones

1. Minerva centraliza clientes, productos, pedidos, ventas e inventario mediante Java 25, Spring Boot 4 y PostgreSQL 18, reduciendo la dependencia de registros manuales dispersos.
2. La arquitectura hexagonal separa dominio, aplicación y adaptadores; MVC organiza la interfaz y DAO/JPA concentra la persistencia. Esta separación se respalda con pruebas unitarias, integración real con PostgreSQL y despliegue reproducible.
3. Spring Security, JWT Bearer, BCrypt, roles y permisos ofrecen control de acceso. El hallazgo CodeQL sobre CSRF se mantiene visible como riesgo aceptado para una API stateless sin cookies de autenticación y cuenta con pruebas compensatorias; no se presenta como inexistente.
4. CI verifica 163 pruebas Java, 22 pruebas JavaScript, controles operativos y Javadoc. CodeQL analiza Java/Kotlin y JavaScript/TypeScript; el SARIF Java conserva un hallazgo evaluado y JavaScript no reporta hallazgos.
5. Railway, los probes, las métricas, los logs JSON y la correlación proporcionan una base observable. La configuración de alertas existe, pero aún debe conectarse a un Prometheus/Alertmanager persistente para demostrar monitoreo histórico.
6. El backup diario cifrado y el restore drill aislado demuestran recuperabilidad técnica sin restaurar sobre producción. El RPO de 24 horas y el RTO de 2 horas permanecen como objetivos hasta contar con ciclos y simulacros representativos.
7. La simulación académica de incidente prueba el flujo documental, no un historial real de atención. MTTA, MTTR y SLA deben calcularse únicamente con tickets reales.
8. El impacto esperado es mejorar trazabilidad, control de inventario y continuidad. El impacto cuantitativo debe medirse con una línea base y datos productivos; no corresponde declarar porcentajes no observados.

## 14.2. Recomendaciones

### 14.2.1. Prioridad inmediata

1. Mantener CI, CodeQL, Javadoc, liveness y backup activos en `main` y exportar evidencias antes de que expiren.
2. Observar varios ciclos diarios de backup y ejecutar trimestralmente un restore drill documentado.
3. Retirar el TCP Proxy permanente cuando termine la necesidad académica o reemplazarlo por un mecanismo administrado y privado.
4. Registrar incidentes reales y revisar MTTA, MTTR, reincidencia y cumplimiento de objetivos.
5. Completar las capturas de las interfaces por rol y del endpoint Prometheus ADMIN usando cuentas controladas y datos de demostración.

### 14.2.2. Madurez operativa

6. Conectar las reglas a Prometheus/Alertmanager y conservar series de latencia, errores, recursos y métricas de negocio.
7. Incorporar un ambiente de staging y un procedimiento de rollback probado antes de automatizar despliegues de alto riesgo.
8. Evaluar backups administrados, PITR, réplicas y alta disponibilidad según criticidad y presupuesto.
9. Ejecutar pruebas JMeter progresivas con una línea base reproducible antes de declarar capacidad máxima.
10. Revisar periódicamente dependencias, secretos, threat model CSRF y permisos administrativos.

# REFERENCIAS TÉCNICAS

Fecha de consulta: 29 de noviembre de 2026.

1. Apache Software Foundation. *Apache JMeter User Manual*. https://jmeter.apache.org/usermanual/
2. GitHub. *Building and testing Java with Maven*. https://docs.github.com/actions/automating-builds-and-tests/building-and-testing-java-with-maven
3. GitHub. *About code scanning with CodeQL*. https://docs.github.com/code-security/code-scanning/introduction-to-code-scanning/about-code-scanning-with-codeql
4. GitHub. *Configuring Dependabot version updates*. https://docs.github.com/code-security/dependabot/dependabot-version-updates/configuring-dependabot-version-updates
5. Micrometer. *Micrometer Documentation*. https://docs.micrometer.io/micrometer/reference/
6. PostgreSQL Global Development Group. *PostgreSQL 18 Documentation*. https://www.postgresql.org/docs/18/
7. Prometheus Authors. *Prometheus Documentation*. https://prometheus.io/docs/introduction/overview/
8. Railway. *Deployments*. https://docs.railway.com/deployments
9. Railway. *Private Networking*. https://docs.railway.com/networking/private-networking
10. Railway. *TCP Proxy*. https://docs.railway.com/networking/tcp-proxy
11. Spring. *Spring Boot Actuator*. https://docs.spring.io/spring-boot/reference/actuator/
12. Spring. *Spring Security Reference*. https://docs.spring.io/spring-security/reference/
13. Spring. *Cross-Site Request Forgery CSRF*. https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
14. Testcontainers. *Testcontainers for Java*. https://java.testcontainers.org/
15. World Wide Web Consortium. *Trace Context*. https://www.w3.org/TR/trace-context/

# ANEXOS TÉCNICOS

- **Anexo A.** Informe consolidado de pruebas y seguridad.
- **Anexo B.** Matriz de trazabilidad de rúbrica, implementación, run y figura.
- **Anexo C.** Javadoc reproducible y artifact de CI.
- **Anexo D.** Manifiesto de figuras reales y saneadas.
- **Anexo E.** Runbooks de observabilidad y backup/restauración.
- **Anexo F.** Validación operativa, smoke test e Issue 1.

Las capturas de interfaces por rol y del endpoint Prometheus ADMIN se incorporarán únicamente cuando exista una sesión legítima con datos de demostración. No se sustituyen por imágenes fabricadas.\n
