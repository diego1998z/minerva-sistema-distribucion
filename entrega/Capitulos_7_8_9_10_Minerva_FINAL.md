# 7. CAPÍTULO VII: VERIFICACIÓN Y DESPLIEGUE V1

Este capítulo presenta la estrategia empleada para verificar el funcionamiento de Minerva y las condiciones de su despliegue inicial en una plataforma cloud. La validación comprende pruebas automatizadas del dominio, los servicios de aplicación, la API REST, la seguridad, la persistencia en PostgreSQL y determinadas funciones del frontend.

La arquitectura principal de Minerva es hexagonal. Esta arquitectura separa el dominio, los casos de uso y la infraestructura mediante puertos y adaptadores, lo que permite comprobar las reglas del negocio sin depender directamente de la interfaz web o de la base de datos. Esta separación también facilita la ejecución de pruebas unitarias y de integración.

La versión evaluada utiliza Java 25, Spring Boot 4.0.0, PostgreSQL, Flyway, Spring Security y una interfaz construida con Tailwind CSS mediante CDN, CSS propio y JavaScript ES Modules. El frontend y la API REST forman parte del mismo servicio Spring Boot desplegado en Railway.

## 7.1. Pruebas funcionales y no funcionales (Validación del servicio)

La validación del servicio se realizó mediante pruebas automatizadas distribuidas en diferentes niveles. Las pruebas no se presentan como evidencia de una metodología TDD, debido a que la existencia de pruebas automatizadas no demuestra por sí sola la aplicación del ciclo prueba fallida, implementación mínima, prueba exitosa y refactorización. En consecuencia, este capítulo se limita a describir las pruebas efectivamente ejecutadas y los resultados registrados.

La estrategia de verificación incluye los siguientes niveles:

| Nivel de prueba | Tecnologías principales | Propósito |
|---|---|---|
| Pruebas unitarias | JUnit 5 y Mockito | Verificar reglas del dominio, validaciones y comportamiento de servicios aislados |
| Pruebas de controladores | JUnit 5, Spring Boot Test y MockMvc | Verificar endpoints, códigos HTTP, validación de solicitudes y respuestas |
| Pruebas de integración | Spring Boot Test y Testcontainers | Verificar la interacción entre la aplicación, PostgreSQL y los adaptadores de persistencia |
| Pruebas de seguridad | Spring Security, login real y JWT | Verificar autenticación, autorización, roles, permisos y respuestas 401/403 |
| Pruebas del frontend | Node.js Test Runner | Verificar formularios, filtros, permisos visuales, descargas y tratamiento de errores |
| Pruebas de migraciones | Flyway y PostgreSQL | Comprobar la aplicación ordenada y consistente de las migraciones V1 a V13 |

La combinación de estos niveles permite validar tanto las reglas internas como los recorridos completos que involucran la API, la base de datos y la interfaz.

### 7.1.1. Pruebas Funcionales (Validación de Módulos y Reglas de Negocio)

Las pruebas funcionales verifican que los módulos implementados respondan de acuerdo con las reglas del negocio. Las funcionalidades evaluadas incluyen autenticación, autorización, usuarios, clientes, proveedores, productos, inventario, pedidos, ventas, reportes y auditoría.

**Autenticación y autorización.**  
Las pruebas de seguridad ejecutan el flujo real de inicio de sesión. El usuario de prueba proporciona sus credenciales al endpoint de autenticación y, cuando estas son válidas, obtiene un token JWT. El token se incorpora posteriormente en las solicitudes protegidas.

Este procedimiento permite comprobar los siguientes comportamientos:

- una solicitud a un recurso protegido sin token recibe una respuesta HTTP 401;
- una solicitud autenticada, pero sin el rol o permiso requerido, recibe una respuesta HTTP 403;
- un usuario autenticado y autorizado puede acceder al recurso correspondiente;
- los permisos se validan en el backend y no dependen únicamente de la visibilidad de los controles en el frontend;
- las contraseñas se almacenan mediante BCrypt y no como texto plano;
- la expiración y validez del token se comprueban antes de autorizar la operación.

**Gestión de usuarios y clientes.**  
El sistema permite la creación de empleados por parte de usuarios administrativos. También permite el registro de clientes y su posterior aprobación o rechazo por parte de un usuario autorizado. Las pruebas verifican la validación de datos requeridos, la unicidad de identificadores y la relación entre la cuenta y la información personal o empresarial correspondiente.

No se encuentran implementadas en la versión actual las funciones de recuperación automática de contraseña, desactivación administrativa de cuentas o modificación dinámica de roles y permisos.

**Productos e inventario.**  
Las pruebas del módulo de inventario verifican:

- registro de productos;
- consulta del catálogo;
- validación del tipo de venta;
- control de cantidades enteras para productos vendidos por unidad;
- control de precisión para productos vendidos a granel;
- registro de entradas de inventario;
- registro de pérdidas con un motivo;
- consulta paginada del historial de movimientos;
- filtros por producto, tipo, origen y rango de fechas;
- cálculo y consulta del stock actual;
- identificación de productos con bajo stock;
- vinculación de los movimientos con su operación de origen.

El historial de movimientos es de solo lectura. Las modificaciones del stock no se realizan editando directamente un registro histórico, sino mediante operaciones de negocio que generan nuevos movimientos trazables.

**Pedidos y control de stock.**  
Las pruebas de pedidos verifican la creación, consulta y transición de estados. También comprueban que el stock se descuente únicamente cuando corresponde según la operación definida y que pueda restaurarse cuando se produce una cancelación válida.

Una regla fundamental consiste en evitar la sobreventa. Para comprobarla, se ejecutan operaciones concurrentes en transacciones independientes sobre una disponibilidad limitada. La prueba verifica que solamente una operación pueda consumir el stock cuando no existe cantidad suficiente para ambas y que el inventario no termine con valores negativos.

**Ventas y devoluciones.**  
Las pruebas relacionadas con ventas verifican la generación de la operación comercial a partir del pedido correspondiente, la persistencia de sus detalles y la relación con el cliente. También se validan las devoluciones y notas de crédito implementadas, de forma que cada ajuste conserve una referencia auditable.

**Reportes de inventario.**  
Los usuarios autorizados pueden exportar movimientos de inventario en formato CSV o XLSX. La funcionalidad admite filtros por producto, tipo de movimiento, origen y rango de fechas.

Las pruebas verifican:

- generación correcta del archivo CSV;
- generación correcta del archivo XLSX;
- presencia de las hojas “Movimientos” y “Resumen” en el archivo Excel;
- aplicación de los filtros solicitados;
- descarga autenticada desde el frontend;
- generación de nombres de archivo seguros;
- sanitización de valores que podrían interpretarse como fórmulas de hoja de cálculo;
- registro de la operación de exportación;
- límite máximo de 5.000 movimientos por archivo;
- respuesta controlada cuando la consulta supera el límite establecido.

Para detectar un exceso sin ejecutar un conteo total innecesario, la persistencia puede consultar hasta 5.001 registros. Si se recupera el registro adicional, el sistema rechaza la exportación e informa que deben aplicarse filtros más específicos.

**Auditoría.**  
Las operaciones relevantes generan eventos de auditoría persistidos. Estos eventos permiten conservar información sobre la acción realizada, su resultado y el usuario involucrado. La versión actual dispone de persistencia de auditoría, pero todavía no cuenta con una pantalla administrativa general para consultar todos los eventos.

### 7.1.2. Pruebas No Funcionales (Validación de Atributos de Calidad)

Las pruebas no funcionales implementadas se concentran en seguridad, integridad, concurrencia, trazabilidad, mantenibilidad y observabilidad. Se ejecutó un *smoke test* público mínimo con Apache JMeter (un usuario, una iteración y tres solicitudes GET), con tres respuestas HTTP 200 y cero errores. Esta verificación confirma disponibilidad básica, pero no constituye una prueba formal de carga o estrés ni permite declarar capacidad máxima, percentiles bajo concurrencia o un SLA histórico.

**Seguridad.**  
La seguridad se implementa mediante Spring Security, JWT, BCrypt, roles y permisos. La API valida la autenticación y autorización antes de ejecutar cada operación protegida. Las variables sensibles, como las credenciales de PostgreSQL y la clave utilizada para firmar los tokens, se proporcionan mediante variables de entorno.

**Integridad de la información.**  
La integridad de la base de datos se protege mediante restricciones, transacciones, validaciones del dominio y migraciones Flyway. Las migraciones se aplican en orden desde V1 hasta V13 y permiten reproducir la estructura requerida por la aplicación.

Hibernate no se utiliza para modificar automáticamente el esquema productivo. La administración del esquema corresponde a Flyway, lo cual reduce el riesgo de cambios no controlados entre ambientes.

**Concurrencia.**  
La prevención de sobreventa se verifica mediante pruebas que ejecutan operaciones concurrentes. El objetivo es garantizar que dos solicitudes simultáneas no puedan consumir la misma cantidad disponible cuando el stock solo permite completar una de ellas.

**Trazabilidad.**  
Los movimientos de inventario conservan información sobre su tipo, origen y operación relacionada. Las exportaciones de reportes generan registros con datos como formato, cantidad de filas, duración y resultado. Esta información facilita la revisión de operaciones y el diagnóstico de errores.

**Mantenibilidad.**  
La arquitectura hexagonal mantiene separadas las reglas del dominio, los casos de uso y las tecnologías de infraestructura. Los puertos definen los contratos y los adaptadores implementan la conexión con PostgreSQL, archivos CSV/XLSX, seguridad y servicios web.

Esta separación reduce el acoplamiento y permite sustituir o probar componentes sin trasladar dependencias técnicas hacia el núcleo del negocio.

**Observabilidad.**  
Minerva incorpora Spring Boot Actuator y Micrometer. La aplicación expone endpoints de verificación de estado y métricas Prometheus. Los endpoints /livez y /readyz permiten comprobar, respectivamente, que el proceso se encuentra activo y que la aplicación está preparada para atender solicitudes.

La existencia de estos endpoints no representa por sí sola una medición histórica de disponibilidad. La configuración de monitoreo externo, alertas y almacenamiento histórico de métricas se mantiene como una mejora pendiente.

### 7.1.3. Resumen de Cumplimiento

La siguiente tabla resume las verificaciones registradas para la versión evaluada:

| Elemento verificado | Evidencia registrada | Resultado |
|---|---|---|
| Suite automatizada Java | 163 pruebas ejecutadas | 163 aprobadas, 0 fallos, 0 errores y 0 omitidas |
| Suite automatizada JavaScript | 22 pruebas ejecutadas | 22 aprobadas, 0 fallos |
| Autenticación JWT | Login real y uso del token | Implementada y verificada |
| Acceso sin autenticación | Respuesta HTTP 401 | Verificado |
| Acceso sin permiso suficiente | Respuesta HTTP 403 | Verificado |
| Prevención de sobreventa | Operaciones concurrentes sobre stock limitado | Verificada |
| Persistencia | PostgreSQL mediante Testcontainers | Verificada |
| Migraciones | Flyway V1 a V13 | Verificadas |
| Historial de movimientos | Filtros y paginación de hasta 100 registros | Verificado |
| Reportes | CSV y XLSX con filtros | Verificados |
| Límite de exportación | Máximo de 5.000 movimientos | Verificado |
| Auditoría de exportaciones | Registro de resultado y datos operativos | Verificada |
| Integración continua | GitHub Actions con Java 25 y Maven | Ejecución satisfactoria |
| Análisis estático | CodeQL para Java/Kotlin y JavaScript/TypeScript | Ejecución satisfactoria; 1 hallazgo CSRF evaluado y documentado |
| Documentación de API | Javadoc con doclint estricto | Artifact reproducible generado en CI |
| Estado de la aplicación | /livez y /readyz | Disponibles |
| Despliegue inicial | Servicio y frontend en Railway | Operativo |

Los resultados presentados corresponden a las evidencias registradas para la versión actual. Si se realizan modificaciones posteriores, las suites deben ejecutarse nuevamente para mantener actualizada la evidencia.

![Evidencia de integración continua](figuras/fig-ci-final.png)

Figura 1. Integración continua satisfactoria: pruebas Java, frontend, controles operativos y Javadoc.

Fuente: Elaboración propia a partir del sistema Minerva.

La ejecución 46231678372 registró 163 pruebas Java y 22 pruebas JavaScript aprobadas. El detalle consolidado se conserva en el informe de pruebas y seguridad y en el enlace verificable del run.

## 7.2. Evidencia de despliegue en plataformas cloud (Versión Inicial)

La versión inicial de Minerva se encuentra desplegada en Railway. El servicio utiliza un contenedor basado en Java 25 para ejecutar Spring Boot 4.0.0. La misma aplicación entrega la API REST y los archivos estáticos del frontend.

La dirección pública del sistema es:

https://backend-production-48c8.up.railway.app/

Aunque el nombre del dominio contiene la palabra “backend”, la dirección también permite acceder a la interfaz web. Esto se debe a que Spring Boot sirve los archivos HTML, CSS y JavaScript desde sus recursos estáticos.

La base de datos productiva utiliza PostgreSQL administrado en Railway. Las credenciales y secretos no se almacenan en el repositorio ni deben incluirse en este documento.

### 7.2.1. Arquitectura del Despliegue Cloud

La arquitectura desplegada se representa de la siguiente manera:

![Arquitectura técnica y operativa de Minerva](figuras/arquitectura_minerva.png)

Figura 2. Arquitectura técnica y operativa de Minerva.

Fuente: Elaboración propia a partir del código, workflows y despliegue verificados.

El diagrama relaciona MVC con los adaptadores de entrada, DAO con los repositorios JPA y la arquitectura hexagonal con el dominio, los puertos y los adaptadores. Los principios SOLID se aplican mediante contratos y dependencias dirigidas hacia el núcleo. La vista operativa agrega CI, CodeQL, Javadoc, Railway, health checks, métricas, backup y restore drill.

El despliegue utiliza las siguientes variables principales:

| Variable | Finalidad |
|---|---|
| DB_URL | Dirección de conexión JDBC a PostgreSQL |
| DB_USERNAME | Usuario de conexión a la base de datos |
| DB_PASSWORD | Contraseña de conexión |
| JWT_SECRET | Clave utilizada para firmar y validar tokens |
| JWT_EXPIRATION_MS | Tiempo configurado de vigencia del token |
| SERVER_PORT o PORT | Puerto proporcionado por el entorno de ejecución |

Los valores reales de estas variables son secretos operativos y no deben incluirse en capturas, anexos ni repositorios.

Actualmente se utiliza una sola réplica del servicio. Por tanto, la configuración no debe presentarse como una solución de alta disponibilidad. La incorporación de réplicas adicionales, balanceo, pruebas de failover y monitoreo externo corresponde a una fase posterior.

### 7.2.2. Evidencia Visual del Sistema en Producción

La evidencia visual permite demostrar que la interfaz no constituye únicamente un prototipo, sino que se encuentra integrada con el backend y PostgreSQL dentro del ambiente desplegado.

![Evidencia saneada del despliegue productivo](figuras/fig-railway-produccion.png)

Figura 3. Servicios backend y PostgreSQL desplegados en Railway.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol ADMIN.**  
El administrador dispone de acceso a las funciones de supervisión general, productos, inventario, pedidos, ventas, clientes, proveedores y usuarios, según los permisos configurados.

[EVIDENCIA VISUAL PENDIENTE: interfaz ADMIN con datos de demostración y sin información personal.]

Figura 4. Interfaz principal del usuario con rol ADMIN.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol ALMACENISTA.**  
El usuario de almacén accede a las operaciones relacionadas con productos e inventario. Puede registrar entradas y pérdidas cuando cuenta con el permiso requerido, así como consultar el historial de movimientos.

[EVIDENCIA VISUAL PENDIENTE: interfaz ALMACENISTA con productos, inventario y operaciones permitidas.]

Figura 5. Interfaz de gestión de inventario para el rol ALMACENISTA.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol VENDEDOR.**  
El vendedor dispone de funciones relacionadas con pedidos y ventas. La interfaz muestra únicamente las opciones correspondientes a sus responsabilidades y permisos.

[EVIDENCIA VISUAL PENDIENTE: interfaz VENDEDOR con pedidos o ventas.]

Figura 6. Interfaz operativa para el rol VENDEDOR.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol CLIENTE.**  
El cliente puede consultar el catálogo, seleccionar productos, administrar su carrito y registrar pedidos. El acceso a información se limita a las operaciones asociadas con su propia cuenta.

[EVIDENCIA VISUAL PENDIENTE: interfaz CLIENTE con catálogo, carrito o pedidos propios.]

Figura 7. Catálogo y proceso de compra del usuario con rol CLIENTE.

Fuente: Elaboración propia a partir del sistema Minerva.

**Reportes de movimientos.**  
La gestión de inventario incluye filtros reutilizados tanto para la consulta del historial como para la exportación. El archivo XLSX contiene las hojas “Movimientos” y “Resumen”, mientras que el formato CSV permite utilizar los datos en otras herramientas.

[EVIDENCIA VISUAL PENDIENTE: filtros de exportación y archivo XLSX de demostración con hojas “Movimientos” y “Resumen”.]

Figura 8. Exportación de movimientos de inventario en formatos CSV y XLSX.

Fuente: Elaboración propia a partir del sistema Minerva.

**Estado operativo.**  
Los endpoints de liveness y readiness permiten verificar el estado básico del servicio sin exponer credenciales.

![Evidencia de liveness, readiness y correlación](figuras/fig-health-request-id.png)

Figura 9. Verificación productiva de liveness, readiness y `X-Request-ID`.

Fuente: Elaboración propia a partir del sistema Minerva.

### 7.2.3. Control de Versiones e Integración Continua (CI)

El código fuente se administra en el repositorio privado `diego1998z/minerva-sistema-distribucion`. La rama predeterminada `main` contiene la versión utilizada para la entrega y recibe cambios organizados mediante commits convencionales.

GitHub Actions ejecuta integración continua ante pushes a `main` y Pull Requests. El pipeline prepara Java 25, ejecuta la suite Java mediante Maven Wrapper, ejecuta las pruebas JavaScript, valida los controles operativos y genera Javadoc con doclint estricto. CodeQL analiza Java/Kotlin y JavaScript/TypeScript en un workflow independiente.

Railway está conectado al repositorio y despliega automáticamente la rama `main`. La configuración productiva utiliza el directorio raíz `/minerva`, healthcheck `/livez`, timeout de 120 segundos y política de reinicio `ON_FAILURE` con tres reintentos. La verificación posterior incluye `/livez`, `/readyz`, logs JSON y correlación mediante `X-Request-ID`.

Por tanto, la situación actual se describe correctamente como:

- integración continua automatizada;
- pruebas Java y JavaScript en GitHub Actions;
- CodeQL, checks operativos y Javadoc reproducible;
- despliegue automático de `main` en Railway;
- verificación operativa posterior al despliegue.

Los detalles del pipeline se desarrollan en el capítulo 9 para evitar duplicar su explicación en este apartado.

### 7.2.4. Validación de Accesos por Roles (Stakeholders)

La validación de accesos se basa en roles y permisos. La interfaz adapta las opciones visibles al usuario autenticado; no obstante, la autorización definitiva se ejecuta en el backend.

| Rol | Funciones principales |
|---|---|
| ADMIN | Supervisión general, usuarios, productos, inventario, pedidos, ventas, clientes y proveedores |
| VENDEDOR | Consulta y gestión de pedidos y ventas de acuerdo con sus permisos |
| ALMACENISTA | Gestión de productos, entradas, pérdidas e historial de inventario |
| CLIENTE | Consulta del catálogo, carrito, registro y consulta de sus propios pedidos |

Los permisos específicos permiten aplicar controles más precisos que la sola identificación del rol. Esto facilita que dos usuarios del mismo tipo puedan tener capacidades distintas si el modelo de autorización así lo requiere.

Las credenciales utilizadas en producción no forman parte de este documento. Para una demostración académica, el equipo debe preparar cuentas de prueba controladas y comunicar sus accesos únicamente por un medio privado.



---

# 8. CAPÍTULO VIII: GESTIÓN DE SOLICITUDES Y CAMBIOS

La gestión de solicitudes y cambios establece un procedimiento para registrar, evaluar, aprobar, implementar y revisar modificaciones en Minerva. Este procedimiento permite conservar trazabilidad entre una necesidad funcional, la modificación técnica realizada y la evidencia utilizada para validarla.

Minerva no dispone de un módulo interno de mesa de ayuda. La gestión externa se apoya en GitHub Issues y en una plantilla versionada para incidentes. Existe una simulación académica cerrada que demuestra el flujo de registro, clasificación, diagnóstico, validación y cierre; no se presenta como una caída productiva real. Las funciones que sí existen dentro de la aplicación se identifican expresamente.

## 8.1. Catálogo de Solicitudes de Servicio (Acceso e Información)

El catálogo permite clasificar las solicitudes frecuentes relacionadas con acceso, usuarios, información y reportes. Su propósito es uniformizar el registro y facilitar la evaluación del impacto.

| Código | Solicitud | Descripción | Estado actual |
|---|---|---|---|
| REQ-001 | Alta de usuario | Creación de empleados o registro de clientes | Implementada parcialmente: el administrador puede crear empleados y los clientes pueden registrarse para aprobación |
| REQ-002 | Modificación de acceso | Cambio de roles, permisos o estado de una cuenta | Pendiente: no existe modificación dinámica de permisos ni desactivación administrativa completa |
| REQ-003 | Restablecimiento de contraseña | Recuperación o cambio de credenciales | Pendiente: no existe flujo automático de recuperación |
| REQ-004 | Solicitud de reporte | Obtención de información operativa | Implementada para movimientos de inventario mediante descarga directa CSV/XLSX |
| REQ-005 | Consulta de auditoría | Revisión de operaciones registradas | Implementada parcialmente: los eventos se persisten, pero no existe una interfaz administrativa general |
| REQ-006 | Incidencia funcional | Registro de un error o comportamiento inesperado | Gestión externa mediante GitHub Issues y plantilla versionada |
| REQ-007 | Mejora funcional | Solicitud de una nueva función o modificación | Gestión externa mediante Issue/RFC y evaluación del equipo |

**Alta de empleados y clientes.**  
La aplicación permite que un administrador registre empleados. Los clientes pueden crear una solicitud de registro y quedan sujetos a aprobación o rechazo. Estas funciones deben diferenciarse de la modificación de roles o permisos, que no está implementada dinámicamente.

**Reportes.**  
Los reportes de movimientos no requieren generar una solicitud manual dentro del sistema. Los usuarios autorizados pueden descargarlos directamente en CSV o XLSX aplicando filtros. El catálogo puede mantenerse para solicitudes de reportes adicionales que todavía no formen parte de Minerva.

**Auditoría.**  
La aplicación almacena eventos de auditoría asociados con operaciones relevantes. Sin embargo, la ausencia de un panel general significa que una solicitud de auditoría completa requeriría actualmente una atención técnica o una función futura.

**Solicitudes pendientes.**  
La recuperación de contraseña, desactivación de usuarios, modificación dinámica de permisos y mesa de ayuda se mantienen fuera del alcance implementado de esta versión.

Los estados recomendados para el seguimiento externo de una solicitud son:

| Estado | Significado |
|---|---|
| Registrada | La solicitud fue recibida y cuenta con información básica |
| En evaluación | Se analiza su viabilidad, impacto y prioridad |
| Aprobada | Se autorizó su implementación |
| Rechazada | No fue autorizada o no corresponde al alcance |
| En implementación | Se encuentra en desarrollo o configuración |
| En validación | Se revisan pruebas y criterios de aceptación |
| Cerrada | Fue atendida y cuenta con evidencia de cierre |

Estos estados se gestionan externamente y no como entidades almacenadas dentro de Minerva. La simulación académica Issue #1 conserva evidencia del cierre del proceso.

## 8.2. Proceso de Gestión de Cambios (Infraestructura y Aplicaciones)

Todo cambio debe vincularse con una necesidad identificable. El proceso debe evitar modificaciones directas en producción sin revisión, evidencia o posibilidad de recuperación.

El flujo propuesto es el siguiente:

~~~text
Necesidad o incidencia
        ↓
Registro de la solicitud
        ↓
Evaluación del impacto y riesgo
        ↓
Aprobación del cambio
        ↓
Implementación en una rama de trabajo
        ↓
Pruebas automatizadas
        ↓
Revisión e integración
        ↓
Despliegue controlado
        ↓
Verificación y cierre
~~~

Este proceso se apoya en Git, GitHub Actions, pruebas automatizadas, CodeQL, migraciones Flyway y el despliegue automático de la rama `main` en Railway.

### 8.2.1. Registro de la solicitud de cambio (RFC)

La solicitud de cambio o RFC debe contener información suficiente para que el equipo comprenda qué se quiere modificar y por qué.

Se recomienda registrar como mínimo:

| Campo | Descripción |
|---|---|
| Identificador | Código único de la solicitud |
| Título | Resumen del cambio |
| Descripción | Situación actual y modificación requerida |
| Justificación | Razón funcional, técnica o de seguridad |
| Componentes afectados | Frontend, backend, base de datos, seguridad o infraestructura |
| Criterios de aceptación | Condiciones verificables para considerar atendido el cambio |
| Riesgos identificados | Posibles efectos negativos |
| Evidencia requerida | Pruebas, capturas, reportes o revisión |
| Estrategia de recuperación | Acciones previstas si el cambio falla |
| Estado | Situación actual de la solicitud |

El uso formal de este formato queda sujeto a la organización del equipo. No se afirma que todas las modificaciones previas cuenten con una RFC documentada.

### 8.2.2. Evaluación del impacto técnico y operativo

La evaluación debe determinar qué componentes podrían verse afectados y cuál es el riesgo de la modificación.

| Nivel de riesgo | Características generales | Validación recomendada |
|---|---|---|
| Bajo | Cambio localizado sin modificación del esquema o de reglas críticas | Revisión y pruebas específicas |
| Medio | Cambio en servicios, endpoints, interfaz o consultas de persistencia | Pruebas unitarias, integración y revisión funcional |
| Alto | Cambio en seguridad, stock, pedidos, migraciones o producción | Suite completa, revisión técnica y despliegue especialmente controlado |

Los principales aspectos que deben revisarse son:

- compatibilidad con las reglas del dominio;
- impacto sobre roles y permisos;
- cambios en contratos de API;
- modificaciones del esquema de PostgreSQL;
- riesgo de pérdida o inconsistencia de datos;
- impacto sobre inventario, pedidos o ventas;
- compatibilidad con la interfaz;
- necesidad de nuevas pruebas;
- efecto sobre el despliegue productivo.

Minerva no dispone de un ambiente staging independiente demostrado. Las pruebas de integración utilizan Testcontainers con PostgreSQL 17 para proporcionar una base aislada y reproducible. Este ambiente automatizado reduce riesgos, pero no sustituye completamente un staging equivalente a producción.

### 8.2.3. Aprobación e implementación controlada

La aprobación debe considerar el alcance, el riesgo, los criterios de aceptación y la evidencia disponible. Una vez autorizado, el cambio se desarrolla y registra mediante Git.

El procedimiento técnico recomendado es:

1. implementar el cambio en una rama o espacio de trabajo controlado;
2. utilizar commits descriptivos y convencionales;
3. agregar o actualizar las pruebas necesarias;
4. revisar que no se incluyan credenciales, archivos generados o datos sensibles;
5. integrar el cambio en la rama correspondiente;
6. ejecutar GitHub Actions;
7. revisar el resultado de la suite automatizada;
8. integrar en `main` para activar el despliegue automático de Railway cuando la versión esté aprobada;
9. verificar el comportamiento productivo;
10. conservar evidencia del resultado.

Los cambios del esquema se gestionan mediante Flyway. Cada modificación nueva debe incorporarse mediante una migración con una versión posterior. Una migración aplicada no debe modificarse para evitar inconsistencias entre ambientes.

En la versión actual se dispone de las migraciones V1 a V13. Flyway verifica el historial durante el inicio de la aplicación y aplica las migraciones pendientes en orden.

### 8.2.4. Plan de retorno o reversión (rollback)

La recuperación de una versión defectuosa de la aplicación requiere una decisión manual, aunque Railway conserva despliegues aptos para rollback o redeploy. La base de datos dispone de backup diario cifrado y restore drill automatizado en PostgreSQL 18 efímero; esta prueba demuestra recuperabilidad técnica del artefacto, pero no constituye una restauración productiva ni un rollback automático del esquema.

El procedimiento propuesto comprende:

1. detener o limitar nuevas operaciones si existe riesgo para los datos;
2. identificar la versión y el componente que originaron el problema;
3. revisar logs, métricas y endpoints de estado;
4. evaluar si corresponde volver a una versión estable de la aplicación;
5. aplicar una migración correctiva cuando el problema involucre el esquema;
6. evitar modificar o eliminar migraciones Flyway ya aplicadas;
7. verificar integridad de datos y funciones críticas;
8. documentar la incidencia, la solución y las acciones preventivas.

La reversión del código no implica necesariamente la reversión del esquema. Si una migración ya modificó datos o estructuras, debe evaluarse una migración correctiva compatible.

Los respaldos y el restore drill cuentan con evidencia reproducible. Aun así, no se afirma un RTO productivo, alta disponibilidad o failover: esas capacidades exigen una recuperación controlada del servicio completo y mediciones adicionales.



---

# 9. CAPÍTULO IX: INTEGRACIÓN CONTINUA Y DESPLIEGUE

Este capítulo describe el flujo técnico utilizado para integrar cambios, verificar la calidad y desplegar Minerva. La versión evaluada cuenta con integración continua y despliegue automático de la rama `main` hacia Railway. La automatización no elimina la revisión humana: un cambio solo se considera apto cuando las pruebas, los controles operativos y el análisis de seguridad finalizan satisfactoriamente.

## 9.1. Pipeline de Integración Continua (CI) y Automatización

El código se administra en el repositorio privado `diego1998z/minerva-sistema-distribucion`. La rama predeterminada `main` representa la versión de entrega. Los cambios se registran mediante commits convencionales y cada push activa las verificaciones reproducibles.

~~~text
Cambio versionado
        ↓
Push a main o Pull Request
        ↓
GitHub Actions
        ├── Pruebas Java 25 / Maven Wrapper / PostgreSQL Testcontainers
        ├── Pruebas JavaScript
        ├── Controles operativos estáticos
        ├── Javadoc con doclint estricto
        └── CodeQL Java/Kotlin y JavaScript/TypeScript
        ↓
Resultado verificable
        ↓
Railway despliega main automáticamente
        ↓
Healthcheck /livez y verificación /readyz
~~~

La ejecución consolidada 46231678372 registró 163 pruebas Java aprobadas, 22 pruebas JavaScript aprobadas, controles operativos satisfactorios y Javadoc generado. CodeQL se ejecutó en el run 46231678322. El análisis Java/Kotlin conserva un hallazgo conocido sobre CSRF deshabilitado; no fue ocultado. La decisión se justifica mediante el modelo JWT Bearer stateless y pruebas compensatorias documentadas. JavaScript/TypeScript no registró hallazgos.

![Evidencia de integración continua](figuras/fig-ci-final.png)

Figura 10. Jobs satisfactorios de pruebas Java, frontend, controles operativos y Javadoc.

Fuente: Elaboración propia a partir de GitHub Actions.

![Evidencia del análisis CodeQL](figuras/fig-codeql-final.png)

Figura 11. Análisis CodeQL y tratamiento documentado del hallazgo CSRF.

Fuente: Elaboración propia a partir de GitHub Actions y los artifacts SARIF.

El pipeline actual incluye pruebas Java y JavaScript, CodeQL, Dependabot, validaciones operativas y documentación Javadoc. No incluye análisis de imagen de contenedor, rollback automático ni promoción entre staging y producción. Estas capacidades se mantienen como mejoras y no se presentan como controles activos.

## 9.2. Herramientas y Mejores Prácticas de Despliegue

| Herramienta o biblioteca | Uso en Minerva | Estado |
|---|---|---|
| Java 25 / Spring Boot 4 | Plataforma de backend y frontend integrado | Implementado |
| Maven Wrapper | Compilación y pruebas reproducibles | Implementado |
| PostgreSQL / Flyway V1–V13 | Persistencia y migraciones versionadas | Implementado |
| Spring Security / JWT / BCrypt | Autenticación y autorización | Implementado |
| Testcontainers PostgreSQL 17 | Integración aislada y reproducible | Implementado |
| GitHub Actions | CI, CodeQL, Javadoc, liveness y backup | Implementado |
| Dependabot | Revisión periódica de Maven, Actions y Docker | Implementado |
| Docker multi-stage | Imagen Java con ejecución non-root | Implementado |
| Railway | Despliegue automático de `main`, logs y healthcheck | Implementado |
| Actuator / Micrometer / Prometheus | Salud y métricas | Implementado |
| Logback JSON / MDC | Logs estructurados y correlación | Implementado |
| Apache JMeter | Smoke test público y planes controlados | Implementado |
| Backup / restore drill | Respaldo cifrado y restauración aislada | Implementado |

Las tecnologías externas permanecen detrás de adaptadores o configuraciones de infraestructura. El dominio y los casos de uso no dependen directamente de Railway, GitHub Actions, JPA o los generadores de archivos.

### 9.2.1. Arquitectura de entornos

| Entorno | Configuración | Finalidad |
|---|---|---|
| Local | Java 25 y PostgreSQL configurable | Desarrollo |
| Integración | GitHub Actions, Java 25, Testcontainers y PostgreSQL 17 | Pruebas reproducibles |
| Restore drill | PostgreSQL 18 efímero en GitHub Actions | Verificar recuperabilidad sin tocar producción |
| Producción | Railway, Java 25 y PostgreSQL 18.7 | Operación desplegada |

No existe un ambiente staging independiente demostrado. Testcontainers y el restore drill reducen riesgos, pero no sustituyen un staging equivalente a producción.

Railway construye el módulo desde `/minerva`, consulta `/livez` como healthcheck y aplica una política `ON_FAILURE` con hasta tres reintentos. La aplicación sirve la API y el frontend dentro del mismo artefacto. Las credenciales productivas se suministran mediante variables y secretos; no se almacenan en el repositorio.

### 9.2.2. Seguridad del pipeline (DevSecOps)

Los controles implementados incluyen:

- secretos fuera del repositorio y escaneo con Gitleaks durante la preparación de la entrega;
- GitHub Actions con permisos mínimos;
- análisis CodeQL para Java/Kotlin y JavaScript/TypeScript;
- Dependabot para Maven, Actions y Docker;
- pruebas de autenticación, autorización, 401, 403 y aislamiento de Actuator;
- JWT Bearer, BCrypt, sesiones stateless y validación de entradas;
- sanitización de fórmulas en archivos exportados;
- contenedor multi-stage ejecutado como usuario no root;
- logs JSON sin tokens, contraseñas o cadenas de conexión;
- backup cifrado, hash SHA-256 y artifact sin dump plano.

El hallazgo `java/spring-disabled-csrf-protection` se mantiene visible y documentado. CSRF permanece deshabilitado porque el navegador no envía credenciales de autenticación implícitas: el JWT se conserva en `sessionStorage` y se incorpora explícitamente al encabezado `Authorization`. El login no emite cookie de sesión y una cookie `JSESSIONID` aislada no autentica al usuario. Esta aceptación deberá revisarse si se incorporan cookies autenticadas o sesiones de servidor.

No se afirma “cero vulnerabilidades”. El resultado correcto es un hallazgo conocido, evaluado y aceptado bajo condiciones concretas, con controles compensatorios y pruebas automatizadas.

### 9.2.3. Recuperación ante fallos

Ante un despliegue defectuoso se aplica el siguiente procedimiento:

1. consultar `/livez` y `/readyz`;
2. revisar logs JSON y `X-Request-ID`;
3. identificar el commit y despliegue relacionados;
4. detener nuevos cambios mientras se diagnostica;
5. utilizar rollback o redeploy de Railway hacia una versión estable cuando corresponda;
6. aplicar una migración correctiva si el problema afecta el esquema, sin modificar migraciones aplicadas;
7. ejecutar verificaciones funcionales y de seguridad;
8. documentar causa, solución y acción preventiva.

La recuperación de la aplicación es distinta de la restauración de datos. Minerva dispone de backup diario cifrado y restore drill en PostgreSQL 18 efímero. El drill demuestra que el artifact puede restaurarse, pero no mide un RTO productivo ni reemplaza un plan de alta disponibilidad.

---
# 10. CAPÍTULO X: GESTIÓN DE CAPACIDAD Y RENDIMIENTO

La gestión de capacidad relaciona la demanda esperada con los recursos necesarios para mantener un servicio estable. Minerva dispone de controles preventivos, métricas, perfiles JMeter y una validación smoke real. Sin embargo, todavía no existe una campaña de carga prolongada que permita declarar capacidad máxima, percentiles bajo concurrencia o un SLA histórico.

## 10.1. Análisis de Capacidad del Servicio

Producción utiliza una réplica del backend y una instancia PostgreSQL. Esta configuración es suficiente para la versión académica operativa, pero no representa alta disponibilidad.

### 10.1.1. Demanda y operaciones relevantes

| Rol | Operaciones representativas |
|---|---|
| ADMIN | Supervisión, usuarios, productos, inventario, pedidos, ventas y reportes |
| VENDEDOR | Pedidos, ventas y clientes según permisos |
| ALMACENISTA | Productos, entradas, pérdidas e historial |
| CLIENTE | Catálogo, carrito, pedidos propios |

Las operaciones con mayor impacto potencial son la autenticación simultánea, consulta del catálogo, confirmación de pedidos, actualización concurrente de stock, consultas filtradas y generación de CSV/XLSX. La exportación se limita a 5.000 movimientos para evitar archivos y consumos de memoria excesivos.

### 10.1.2. Evidencia de rendimiento disponible

El perfil `public-smoke.jmx` ejecutó un usuario y una iteración sobre tres endpoints de lectura:

| Solicitud | Resultado | Tiempo observado |
|---|---:|---:|
| `GET /` | HTTP 200 | 784 ms |
| `GET /livez` | HTTP 200 | 323 ms |
| `GET /readyz` | HTTP 200 | 325 ms |

El resultado consolidado fue tres muestras, cero errores, promedio 477,33 ms, mínimo 323 ms y máximo 784 ms. Esta evidencia demuestra respuesta básica durante la ejecución registrada; no representa capacidad máxima ni comportamiento bajo carga.

Los perfiles y el wrapper PowerShell incorporan guardas para evitar cargas accidentales contra producción. Los escenarios de 5, 15 y 30 usuarios permanecen como pruebas controladas futuras que deben ejecutarse con cuentas y datos de demostración.

### 10.1.3. Recursos y controles

| Recurso o riesgo | Control/evidencia actual |
|---|---|
| CPU y memoria | Métricas Railway y JVM/Actuator |
| Conexiones PostgreSQL | Readiness y métricas de datasource |
| Consultas/archivos grandes | Paginación y límite de 5.000 movimientos |
| Sobreventa | Prueba concurrente e integridad transaccional |
| Errores HTTP | Logs JSON y métricas HTTP |
| Latencia | Histograma HTTP y planes JMeter |
| Reportes | Duración, resultado y filas en logs/métricas |
| Disponibilidad básica | `/livez`, `/readyz` y workflow cada 30 minutos |
| Recuperabilidad | Backup diario y restore drill aislado |

Los resultados deben distinguir errores funcionales, rechazos esperados y fallos de infraestructura. Una respuesta controlada por superar un límite no equivale a un HTTP 500.

### 10.1.4. Objetivos y límites de interpretación

| Indicador | Objetivo inicial | Evidencia actual |
|---|---|---|
| Tiempo habitual | menor a 3 s | smoke público por debajo de 1 s en tres GET |
| Disponibilidad | igual o superior a 95 % | sondas exitosas; sin historial suficiente para SLA |
| Errores smoke | 0 % | 0/3 en la ejecución registrada |
| Readiness | `UP` | verificado en producción |
| Capacidad concurrente | por determinar | requiere campaña controlada |
| p95 bajo carga | por determinar | requiere campaña controlada |
| Reportes | máximo 5.000 movimientos | implementado y probado |

Los tiempos del smoke no deben extrapolarse a operaciones autenticadas, escrituras o carga concurrente. Los umbrales de CPU, memoria y conexiones deben ajustarse después de obtener una línea base productiva.

## 10.2. Planificación y Herramientas de Monitoreo de Desempeño

### 10.2.1. Herramientas implementadas

| Herramienta | Finalidad | Estado |
|---|---|---|
| Spring Boot Actuator | Salud y métricas operativas | Implementado |
| Micrometer / Prometheus | Métricas JVM, HTTP y de negocio | Implementado |
| Logs JSON / MDC | Eventos y correlación | Implementado |
| `/livez` y `/readyz` | Vida y preparación | Implementado |
| GitHub Actions | Liveness cada 30 min | Implementado |
| Railway | Despliegues, logs y recursos | Implementado |
| Apache JMeter | Smoke real y planes controlados | Implementado |
| Reglas Prometheus | Umbrales versionados | Preparadas, no conectadas a Alertmanager |
| Grafana / almacenamiento histórico | Dashboards y tendencias | No implementado |

La exposición de métricas no equivale a almacenamiento histórico. El documento distingue controles activos de reglas preparadas.

### 10.2.2. Indicadores y umbrales iniciales

| Indicador | Normal | Advertencia | Crítico |
|---|---|---|---|
| Tiempo de respuesta | < 2 s | 2–3 s | > 3 s |
| Disponibilidad | ≥ 95 % | tendencia descendente | servicio inaccesible |
| CPU | < 80 % | > 80 % durante 5 min | saturación sostenida |
| Memoria | < 85 % | > 85 % durante 5 min | agotamiento |
| Errores técnicos | ≤ 1 % | > 1 % en 5 min | crecimiento de 5xx |
| Readiness | `UP` | intermitente | `DOWN` |
| Inventario | sin diferencias | diferencia en revisión | stock negativo/doble descuento |
| Backup diario | ejecución satisfactoria | retraso | fallo o artifact inválido |

Estos valores son umbrales iniciales y no resultados históricos. Deben recalibrarse con una línea base.

### 10.2.3. Frecuencia y responsables

| Actividad | Frecuencia | Responsable | Evidencia |
|---|---|---|---|
| Liveness externo | cada 30 minutos | Infraestructura | GitHub Actions |
| Health/readiness | despliegues e incidentes | Administrador/equipo técnico | respuesta de endpoints |
| CI y CodeQL | cada cambio en main/PR | Responsable del cambio | runs de Actions |
| Revisión de logs | ante alertas/incidentes | Backend/soporte | logs saneados |
| Backup + restore drill | diario | Infraestructura | artifact y reporte |
| Métricas/capacidad | semanal/mensual | Equipo técnico | informe de tendencia |
| JMeter controlado | antes de cambios relevantes | Pruebas | JTL/reporte saneado |

Los responsables nominales deben completarse con la asignación real del equipo antes de entregar.

### 10.2.4. Procedimiento de mejora

1. detectar la anomalía mediante logs, métricas, health checks o reporte;
2. registrar evidencia y correlación;
3. clasificar impacto y prioridad;
4. diagnosticar código, base de datos, infraestructura y cambios recientes;
5. contener la operación si existe riesgo de inconsistencia;
6. corregir mediante cambio versionado;
7. validar con CI y pruebas específicas;
8. desplegar desde `main`;
9. comprobar salud y flujo afectado;
10. documentar causa y prevención.

Las mejoras pueden incluir índices, optimización de consultas, reducción de respuestas, ajustes del pool, límites de recursos, staging, réplicas o alertas. Escalar sin identificar el cuello de botella puede elevar costos sin resolver el problema.

---

# Control de evidencias previo al ensamblado final

## Evidencia ya disponible y saneada

1. CI Java, frontend, controles operativos y Javadoc.
2. CodeQL Java/Kotlin y JavaScript/TypeScript.
3. Railway backend/PostgreSQL.
4. `/livez`, `/readyz` y `X-Request-ID`.
5. Logs JSON estructurados.
6. Backup cifrado y restore drill aislado.
7. Issue #1 de simulación académica.
8. Diagrama propio de arquitectura.

## Evidencia visual todavía pendiente

1. Interfaz ADMIN.
2. Interfaz ALMACENISTA.
3. Interfaz VENDEDOR.
4. Interfaz CLIENTE con catálogo y carrito/pedidos.
5. Exportación CSV y XLSX con datos de demostración.
6. Historial de movimientos y filtros.
7. Prometheus autenticado como ADMIN, si se incorpora al anexo visual.

Las cuentas de demostración deben comunicarse por un medio privado. Ninguna captura puede mostrar contraseñas, tokens, cadenas de conexión, DNI, teléfonos o información personal innecesaria.
