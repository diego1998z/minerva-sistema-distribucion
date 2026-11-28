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

Las pruebas no funcionales implementadas se concentran en seguridad, integridad, concurrencia, trazabilidad, mantenibilidad y observabilidad. No se han ejecutado todavía pruebas formales de carga mediante Apache JMeter ni mediciones históricas de disponibilidad mediante UptimeRobot. Por ello, este documento no presenta tiempos de respuesta promedio, porcentajes históricos de disponibilidad o capacidades máximas de usuarios concurrentes como resultados alcanzados.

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
| Suite automatizada Java | 154 pruebas ejecutadas | 154 aprobadas, 0 fallos y 0 errores |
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
| Estado de la aplicación | /livez y /readyz | Disponibles |
| Despliegue inicial | Servicio y frontend en Railway | Operativo |

Los resultados presentados corresponden a las evidencias registradas para la versión actual. Si se realizan modificaciones posteriores, las suites deben ejecutarse nuevamente para mantener actualizada la evidencia.

[INSERTAR FIGURA 1 AQUÍ: captura completa del resultado de Maven donde se observen 154 pruebas Java, 0 fallos y 0 errores]

Figura 1. Resultado satisfactorio de la suite automatizada Java.

Fuente: Elaboración propia a partir del sistema Minerva.

[INSERTAR FIGURA 2 AQUÍ: captura completa de la ejecución de Node.js donde se observen 22 pruebas JavaScript aprobadas]

Figura 2. Resultado satisfactorio de las pruebas automatizadas del frontend.

Fuente: Elaboración propia a partir del sistema Minerva.

## 7.2. Evidencia de despliegue en plataformas cloud (Versión Inicial)

La versión inicial de Minerva se encuentra desplegada en Railway. El servicio utiliza un contenedor basado en Java 25 para ejecutar Spring Boot 4.0.0. La misma aplicación entrega la API REST y los archivos estáticos del frontend.

La dirección pública del sistema es:

https://backend-production-48c8.up.railway.app/

Aunque el nombre del dominio contiene la palabra “backend”, la dirección también permite acceder a la interfaz web. Esto se debe a que Spring Boot sirve los archivos HTML, CSS y JavaScript desde sus recursos estáticos.

La base de datos productiva utiliza PostgreSQL administrado en Railway. Las credenciales y secretos no se almacenan en el repositorio ni deben incluirse en este documento.

### 7.2.1. Arquitectura del Despliegue Cloud

La arquitectura desplegada se representa de la siguiente manera:

~~~text
Usuario
  │
  │ HTTPS
  ▼
Railway
Servicio Minerva
Java 25 y Spring Boot 4.0.0
  ├── Frontend
  │   HTML, Tailwind CSS, CSS propio y JavaScript ES Modules
  │
  ├── API REST
  │   Autenticación JWT, roles, permisos y casos de uso
  │
  └── Flyway
      Validación y aplicación de migraciones V1 a V13
  │
  │ Conexión configurada mediante variables de entorno
  ▼
PostgreSQL administrado en Railway
~~~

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

[INSERTAR FIGURA 3 AQUÍ: captura del proyecto Railway donde se observen el servicio Minerva y PostgreSQL, ocultando variables, credenciales, tokens y datos sensibles]

Figura 3. Servicios de Minerva y PostgreSQL desplegados en Railway.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol ADMIN.**  
El administrador dispone de acceso a las funciones de supervisión general, productos, inventario, pedidos, ventas, clientes, proveedores y usuarios, según los permisos configurados.

[INSERTAR FIGURA 4 AQUÍ: captura de la interfaz ADMIN mostrando el menú lateral y el dashboard o la gestión de productos e inventario]

Figura 4. Interfaz principal del usuario con rol ADMIN.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol ALMACENISTA.**  
El usuario de almacén accede a las operaciones relacionadas con productos e inventario. Puede registrar entradas y pérdidas cuando cuenta con el permiso requerido, así como consultar el historial de movimientos.

[INSERTAR FIGURA 5 AQUÍ: captura de la interfaz ALMACENISTA mostrando productos e inventario y las opciones de registrar entrada o pérdida]

Figura 5. Interfaz de gestión de inventario para el rol ALMACENISTA.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol VENDEDOR.**  
El vendedor dispone de funciones relacionadas con pedidos y ventas. La interfaz muestra únicamente las opciones correspondientes a sus responsabilidades y permisos.

[INSERTAR FIGURA 6 AQUÍ: captura de la interfaz VENDEDOR mostrando pedidos, ventas o el detalle de un pedido]

Figura 6. Interfaz operativa para el rol VENDEDOR.

Fuente: Elaboración propia a partir del sistema Minerva.

**Interfaz del rol CLIENTE.**  
El cliente puede consultar el catálogo, seleccionar productos, administrar su carrito y registrar pedidos. El acceso a información se limita a las operaciones asociadas con su propia cuenta.

[INSERTAR FIGURA 7 AQUÍ: captura combinada o dos capturas contiguas de la interfaz CLIENTE mostrando el catálogo y el carrito o sus pedidos]

Figura 7. Catálogo y proceso de compra del usuario con rol CLIENTE.

Fuente: Elaboración propia a partir del sistema Minerva.

**Reportes de movimientos.**  
La gestión de inventario incluye filtros reutilizados tanto para la consulta del historial como para la exportación. El archivo XLSX contiene las hojas “Movimientos” y “Resumen”, mientras que el formato CSV permite utilizar los datos en otras herramientas.

[INSERTAR FIGURA 8 AQUÍ: captura combinada de los filtros de exportación y de los archivos CSV/XLSX generados; para XLSX mostrar las hojas Movimientos y Resumen]

Figura 8. Exportación de movimientos de inventario en formatos CSV y XLSX.

Fuente: Elaboración propia a partir del sistema Minerva.

**Estado operativo.**  
Los endpoints de liveness y readiness permiten verificar el estado básico del servicio sin exponer credenciales.

[INSERTAR FIGURA 9 AQUÍ: captura combinada del navegador mostrando las respuestas satisfactorias de /livez y /readyz]

Figura 9. Verificación de disponibilidad operativa mediante liveness y readiness.

Fuente: Elaboración propia a partir del sistema Minerva.

### 7.2.3. Control de Versiones e Integración Continua (CI)

El código fuente se administra mediante Git y GitHub. La rama Diego contiene la versión utilizada para la entrega y recibe cambios organizados mediante commits convencionales.

GitHub Actions ejecuta integración continua cuando se producen los eventos configurados sobre la rama Diego o los Pull Requests. El pipeline prepara Java 25 y ejecuta la suite Java mediante Maven Wrapper con el comando clean test.

La integración continua permite detectar errores de compilación y fallos de pruebas antes de considerar una versión como candidata para el despliegue. Sin embargo, el workflow actual no realiza el despliegue automático a Railway. La publicación productiva se ejecuta manualmente mediante Railway CLI después de revisar el resultado de las pruebas.

Por tanto, la situación actual se describe correctamente como:

- integración continua automatizada;
- verificación de pruebas mediante GitHub Actions;
- despliegue manual y controlado en Railway;
- ausencia de entrega o despliegue continuo automatizado.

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

Minerva no dispone actualmente de un módulo interno de tickets o mesa de ayuda. Por esta razón, el catálogo y el proceso descritos en este capítulo representan una propuesta organizacional para la gestión del servicio. Las funciones que sí existen dentro de la aplicación se identifican expresamente.

## 8.1. Catálogo de Solicitudes de Servicio (Acceso e Información)

El catálogo permite clasificar las solicitudes frecuentes relacionadas con acceso, usuarios, información y reportes. Su propósito es uniformizar el registro y facilitar la evaluación del impacto.

| Código | Solicitud | Descripción | Estado actual |
|---|---|---|---|
| REQ-001 | Alta de usuario | Creación de empleados o registro de clientes | Implementada parcialmente: el administrador puede crear empleados y los clientes pueden registrarse para aprobación |
| REQ-002 | Modificación de acceso | Cambio de roles, permisos o estado de una cuenta | Pendiente: no existe modificación dinámica de permisos ni desactivación administrativa completa |
| REQ-003 | Restablecimiento de contraseña | Recuperación o cambio de credenciales | Pendiente: no existe flujo automático de recuperación |
| REQ-004 | Solicitud de reporte | Obtención de información operativa | Implementada para movimientos de inventario mediante descarga directa CSV/XLSX |
| REQ-005 | Consulta de auditoría | Revisión de operaciones registradas | Implementada parcialmente: los eventos se persisten, pero no existe una interfaz administrativa general |
| REQ-006 | Incidencia funcional | Registro de un error o comportamiento inesperado | Proceso externo propuesto; no existe módulo interno de tickets |
| REQ-007 | Mejora funcional | Solicitud de una nueva función o modificación | Proceso externo propuesto y sujeto a evaluación |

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

Estos estados se proponen como parte del procedimiento organizacional y no como estados almacenados actualmente por un módulo de tickets.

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

Este proceso se apoya en Git, GitHub Actions, pruebas automatizadas, migraciones Flyway y despliegues manuales en Railway.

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
8. desplegar manualmente en Railway cuando la versión esté aprobada;
9. verificar el comportamiento productivo;
10. conservar evidencia del resultado.

Los cambios del esquema se gestionan mediante Flyway. Cada modificación nueva debe incorporarse mediante una migración con una versión posterior. Una migración aplicada no debe modificarse para evitar inconsistencias entre ambientes.

En la versión actual se dispone de las migraciones V1 a V13. Flyway verifica el historial durante el inicio de la aplicación y aplica las migraciones pendientes en orden.

### 8.2.4. Plan de retorno o reversión (rollback)

La recuperación ante un cambio defectuoso se plantea actualmente como un procedimiento manual. No existe un rollback automático configurado ni evidencia de una recuperación automatizada de la base de datos.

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

La disponibilidad de respaldos y la restauración de PostgreSQL deben verificarse y documentarse antes de presentarlas como mecanismos operativos garantizados. En consecuencia, este documento no afirma que exista una estrategia de recuperación ante desastres completamente probada.



---

# 9. CAPÍTULO IX: INTEGRACIÓN CONTINUA Y DESPLIEGUE

Este capítulo describe el proceso técnico utilizado para integrar cambios, ejecutar pruebas y desplegar Minerva. A diferencia del capítulo 7, que presenta resultados y evidencias, este capítulo explica el flujo operativo.

La versión actual cuenta con integración continua mediante GitHub Actions y despliegue manual mediante Railway CLI. Por ello, no se utiliza la expresión “despliegue continuo automatizado” para describir el estado actual.

## 9.1. Pipeline de Integración Continua (CI) y Automatización

El código se administra en GitHub. La rama Diego contiene la versión utilizada para esta entrega. Los cambios se organizan mediante commits convencionales que describen su intención, por ejemplo, funcionalidades, correcciones, pruebas o modificaciones de base de datos.

El pipeline actual puede representarse así:

~~~text
Cambio en el código
        ↓
Commit convencional
        ↓
Push a la rama Diego o Pull Request
        ↓
GitHub Actions
        ↓
Configuración de Eclipse Temurin Java 25
        ↓
Ejecución de Maven Wrapper
clean test
        ↓
Resultado de integración continua
        ↓
Revisión manual
        ↓
Despliegue mediante Railway CLI
        ↓
Verificación de producción
~~~

La ejecución de clean test compila el código, compila las pruebas y ejecuta la suite Java. Cuando una prueba falla, GitHub Actions marca la ejecución como fallida y proporciona los registros para revisar el problema.

Actualmente, el workflow no incluye:

- despliegue automático a Railway;
- ejecución de las pruebas JavaScript;
- análisis automatizado de vulnerabilidades;
- análisis de imágenes de contenedor;
- rollback automático;
- promoción automática entre ambientes.

Estas capacidades pueden incorporarse gradualmente. Su ausencia no impide utilizar integración continua, pero limita el alcance del pipeline actual.

[INSERTAR FIGURA 10 AQUÍ: captura de GitHub Actions donde se observen la rama Diego, el workflow ejecutado y el estado verde o exitoso]

Figura 10. Ejecución satisfactoria del pipeline de integración continua.

Fuente: Elaboración propia a partir del sistema Minerva.

## 9.2. Herramientas y Mejores Prácticas de Despliegue

Minerva utiliza herramientas orientadas a compilación, persistencia, seguridad, reportes, registros y observabilidad.

| Herramienta o biblioteca | Uso en Minerva | Estado |
|---|---|---|
| Java 25 | Plataforma principal de ejecución | Implementado |
| Spring Boot 4.0.0 | Configuración y ejecución de la aplicación | Implementado |
| Spring Security | Autenticación JWT y autorización por roles y permisos | Implementado |
| PostgreSQL | Persistencia relacional | Implementado |
| Flyway | Versionamiento y aplicación de migraciones V1 a V13 | Implementado |
| Apache POI | Generación de reportes XLSX | Implementado |
| Apache Commons CSV | Generación de reportes CSV | Implementado |
| Google Guava | Utilidades de apoyo para procesamiento | Implementado |
| Logback | Registro de eventos operativos y errores | Implementado |
| Micrometer | Instrumentación y métricas | Implementado |
| Spring Boot Actuator | Endpoints operativos y de observabilidad | Implementado |
| Prometheus | Formato y exposición de métricas | Implementado |
| Testcontainers | PostgreSQL aislado para pruebas de integración | Implementado |
| GitHub Actions | Integración continua | Implementado |
| Railway CLI | Despliegue manual | Implementado |

El uso de estas bibliotecas responde a responsabilidades específicas. Apache POI y Commons CSV se encuentran detrás de adaptadores de salida para reportes, mientras que la aplicación invoca contratos definidos en sus puertos. De esta manera, las tecnologías de generación de archivos permanecen separadas de las reglas del dominio.

Logback registra eventos y errores relevantes. La información sensible, como contraseñas o tokens, no debe incluirse en los mensajes de log.

### 9.2.1. Arquitectura de entornos (Environment Management)

La versión actual distingue tres contextos principales:

| Entorno | Configuración | Finalidad |
|---|---|---|
| Local | Java 25 y PostgreSQL configurable mediante variables de entorno | Desarrollo y validación manual |
| Integración automatizada | Java 25, Spring Boot Test, Testcontainers y PostgreSQL 17 | Pruebas reproducibles y aisladas |
| Producción | Railway, Java 25, Spring Boot y PostgreSQL administrado | Operación del sistema desplegado |

No existe evidencia de un ambiente staging independiente. En consecuencia, no debe presentarse como un entorno actualmente operativo.

Las configuraciones sensibles se externalizan mediante variables de entorno. El archivo de configuración define valores y referencias, pero las credenciales productivas son proporcionadas por Railway.

El frontend se distribuye dentro del mismo artefacto Spring Boot. Esta decisión simplifica el despliegue inicial porque no requiere servicios independientes para frontend y backend. Como consecuencia, ambos componentes siguen el mismo ciclo de publicación.

### 9.2.2. Seguridad en el pipeline (DevSecOps)

Las prácticas de seguridad implementadas incluyen:

- exclusión de credenciales del repositorio;
- configuración de secretos mediante variables de entorno;
- autenticación JWT;
- hash de contraseñas con BCrypt;
- autorización por roles y permisos;
- validación de datos de entrada;
- protección de endpoints;
- migraciones versionadas;
- pruebas automatizadas de respuestas 401 y 403;
- sanitización de contenido exportado a hojas de cálculo;
- registro de operaciones relevantes.

Antes de publicar cambios, se debe comprobar que el commit no incluya:

- contraseñas;
- claves JWT;
- tokens;
- archivos .env;
- respaldos de base de datos;
- logs con información sensible;
- carpetas de compilación;
- configuraciones locales del editor;
- archivos de error de la máquina virtual.

Actualmente no se encuentran implementados análisis automatizados mediante Dependabot, CodeQL, Snyk u OWASP Dependency Check. Tampoco se dispone de análisis automático de la imagen del contenedor. Estas medidas se consideran mejoras pendientes.

Una evolución recomendada del pipeline sería:

~~~text
Compilación
   ↓
Pruebas Java
   ↓
Pruebas JavaScript
   ↓
Análisis de dependencias
   ↓
Análisis estático
   ↓
Construcción de imagen
   ↓
Despliegue condicionado
~~~

Este flujo representa una mejora propuesta, no el comportamiento del pipeline actual.

### 9.2.3. Estrategia de recuperación ante fallos y rollback manual

La estrategia de recuperación actual se basa en intervención manual y revisión de evidencias. Ante un fallo después del despliegue, el equipo debe:

1. consultar /livez y /readyz;
2. revisar los logs de la aplicación;
3. identificar si el fallo corresponde a configuración, código, base de datos o infraestructura;
4. detener cambios adicionales hasta comprender el problema;
5. valorar el retorno a una versión estable del servicio;
6. aplicar una migración correctiva cuando corresponda;
7. ejecutar verificaciones funcionales después de la recuperación;
8. documentar la causa y las acciones realizadas.

La recuperación del servicio no debe confundirse con la restauración de datos. Si un cambio afecta información persistida, debe existir un análisis específico antes de modificar o restaurar PostgreSQL.

Minerva cuenta con liveness, readiness, Actuator, Micrometer y logs para apoyar el diagnóstico. Sin embargo, no dispone de rollback automático, pruebas documentadas de failover ni un procedimiento de recuperación ante desastres completamente validado.



---

# 10. CAPÍTULO X: GESTIÓN DE CAPACIDAD Y RENDIMIENTO

La gestión de capacidad permite relacionar la demanda esperada con los recursos necesarios para mantener un servicio estable. En Minerva, este análisis se presenta como una planificación técnica basada en las operaciones disponibles y los controles ya implementados.

No se han ejecutado todavía pruebas formales de carga o estrés. Por ello, los escenarios, indicadores y umbrales de este capítulo se consideran objetivos de evaluación y no resultados productivos comprobados.

## 10.1. Análisis de Capacidad del Servicio

El análisis considera las operaciones que pueden generar consumo de CPU, memoria, conexiones, almacenamiento y transferencia de datos. También identifica límites preventivos incorporados para evitar consultas o archivos excesivamente grandes.

La configuración productiva utiliza una réplica del servicio. Esta condición es suficiente para la versión inicial, pero no representa alta disponibilidad. La necesidad de escalamiento deberá determinarse mediante mediciones reales.

### 10.1.1. Demanda del servicio

La demanda proviene de cuatro grupos principales de usuarios:

| Rol | Operaciones representativas |
|---|---|
| ADMIN | Supervisión, usuarios, productos, inventario, pedidos, ventas y reportes |
| VENDEDOR | Consulta y actualización de pedidos, ventas y clientes |
| ALMACENISTA | Registro de productos, entradas, pérdidas y consulta del historial |
| CLIENTE | Catálogo, carrito, creación de pedidos y consulta de sus operaciones |

Las operaciones con mayor impacto potencial son:

- autenticación simultánea;
- consulta del catálogo con imágenes;
- creación de pedidos;
- transición de estados de pedidos;
- actualización de stock;
- consultas filtradas del historial;
- exportación de reportes CSV/XLSX;
- consultas de bajo stock;
- acceso concurrente a PostgreSQL.

La exportación XLSX puede requerir mayor memoria que una respuesta JSON habitual porque genera un archivo binario. Para limitar el riesgo, cada reporte admite como máximo 5.000 movimientos.

### 10.1.2. Escenarios de evaluación

Los siguientes escenarios se proponen para una futura prueba de carga:

| Escenario | Usuarios concurrentes propuestos | Objetivo |
|---|---:|---|
| Operación básica | 5 | Verificar el comportamiento en una carga inicial |
| Operación moderada | 15 | Observar latencia, errores y uso de recursos |
| Operación alta | 30 | Identificar degradación y posibles cuellos de botella |
| Estrés progresivo | Incremento controlado | Determinar el punto de saturación |
| Recuperación | Reducción posterior de la carga | Comprobar si el servicio recupera estabilidad |

Estos valores no representan la capacidad máxima de Minerva. Constituyen puntos de partida para un ensayo que deberá ejecutarse mediante una herramienta como Apache JMeter.

La prueba futura deberá incluir combinaciones de operaciones y no solamente solicitudes repetidas a un endpoint. Por ejemplo:

- inicio de sesión;
- consulta de productos;
- creación de pedidos;
- consulta de historial;
- registro de entradas;
- exportación de reportes.

Antes de ejecutar la prueba deben prepararse datos controlados y cuentas específicas, evitando utilizar credenciales productivas reales.

### 10.1.3. Recursos que deben evaluarse

| Recurso | Qué debe observarse | Riesgo asociado |
|---|---|---|
| CPU | Uso promedio y picos | Procesamiento lento o saturación |
| Memoria | Consumo y crecimiento durante operaciones | Agotamiento de memoria |
| Conexiones PostgreSQL | Uso simultáneo y tiempos de espera | Bloqueo o rechazo de conexiones |
| Almacenamiento | Crecimiento de datos, logs y archivos temporales | Falta de espacio |
| Red | Transferencia y latencia | Descargas lentas o timeouts |
| Tiempo de respuesta | Promedio, máximo y percentil 95 | Degradación percibida |
| Errores HTTP | Cantidad y distribución por código | Fallos funcionales o de capacidad |
| Rendimiento de consultas | Duración de consultas frecuentes | Cuellos de botella en persistencia |
| Generación de reportes | Tiempo, memoria y tamaño del archivo | Consumo elevado de recursos |
| Bloqueos y concurrencia | Esperas y conflictos transaccionales | Reducción del rendimiento |

Los resultados deben distinguir entre errores funcionales, rechazos esperados y fallos de infraestructura. Por ejemplo, una respuesta controlada por superar 5.000 filas no debe interpretarse de la misma manera que un error HTTP 500.

### 10.1.4. Criterios de rendimiento y crecimiento

Minerva incorpora controles preventivos para reducir consultas y archivos excesivos:

| Control implementado | Aplicación |
|---|---|
| Paginación del historial | Máximo de 100 registros por página |
| Límite de reportes | Máximo de 5.000 movimientos |
| Detección de exceso | Consulta de hasta 5.001 registros sin conteo total |
| Filtros | Producto, tipo, origen y rango de fechas |
| Índices de base de datos | Apoyo a pedidos, inventario, bajo stock y auditoría |
| Control transaccional | Protección de operaciones críticas |
| Prevención de sobreventa | Validación y concurrencia sobre stock |
| Liveness y readiness | Verificación del estado básico del servicio |
| Auditoría de exportaciones | Registro de duración, resultado y cantidad de filas |

Los objetivos propuestos son:

| Indicador | Objetivo inicial | Estado |
|---|---|---|
| Tiempo de respuesta | Menor a 3 segundos para operaciones habituales | Pendiente de medición formal |
| Disponibilidad | Igual o superior a 95 % | Pendiente de monitoreo histórico |
| Errores bajo carga | Umbral por definir después de establecer una línea base | Pendiente |
| Uso de CPU | Umbral por definir según recursos asignados | Pendiente |
| Uso de memoria | Umbral por definir según recursos asignados | Pendiente |
| Almacenamiento disponible | Umbral por definir según crecimiento observado | Pendiente |
| Percentil 95 | Valor por determinar mediante pruebas | Pendiente |
| Usuarios máximos | Capacidad aún no determinada | Pendiente |

Los valores de tres segundos y 95 % se consideran objetivos del servicio. No se presentan como resultados alcanzados porque aún no existe evidencia histórica suficiente.

El crecimiento debe evaluarse antes de incrementar recursos. Si aparece degradación, primero corresponde identificar la causa: consultas sin índices, tamaño de respuestas, generación de archivos, número de conexiones, bloqueos, consumo de memoria o limitaciones de infraestructura.

## 10.2. Planificación y Herramientas de Monitoreo de Desempeño

El monitoreo debe combinar información de la aplicación, la infraestructura y PostgreSQL. En la versión actual existen mecanismos básicos de observabilidad, pero no una plataforma completa de alertas o dashboards históricos.

### 10.2.1. Herramientas implementadas y propuestas

| Herramienta | Finalidad | Estado |
|---|---|---|
| Spring Boot Actuator | Exponer información operativa y endpoints de salud | Implementado |
| Micrometer | Instrumentar métricas de la aplicación | Implementado |
| Prometheus | Exponer métricas en formato compatible | Implementado |
| Logback | Registrar eventos, errores y operaciones | Implementado |
| /livez | Comprobar que el proceso está activo | Implementado |
| /readyz | Comprobar que el servicio está preparado | Implementado |
| Railway | Consultar despliegues, logs y consumo disponible | Implementado |
| Apache JMeter | Ejecutar pruebas de carga y estrés | Propuesto |
| Grafana | Visualizar series históricas y dashboards | Pendiente |
| Alertas automáticas | Notificar sobre umbrales críticos | Pendiente |
| Monitoreo externo | Medir disponibilidad desde fuera de Railway | Pendiente |
| Revisión sistemática de PostgreSQL | Analizar conexiones y consultas | Propuesta |

La exposición de métricas no equivale a una solución de monitoreo completa. Para obtener tendencias se necesita recolectar, almacenar y visualizar las métricas durante un periodo representativo.

### 10.2.2. Indicadores y umbrales de seguimiento

| Indicador | Fuente potencial | Umbral o criterio |
|---|---|---|
| Estado de liveness | /livez | Debe responder satisfactoriamente |
| Estado de readiness | /readyz | Debe responder satisfactoriamente |
| Tiempo de respuesta | Aplicación o prueba de carga | Objetivo inicial menor a 3 segundos |
| Disponibilidad | Monitor externo | Objetivo inicial igual o superior a 95 % |
| Errores HTTP 5xx | Logs y métricas | Umbral pendiente de definir |
| Uso de CPU | Railway | Umbral pendiente de definir |
| Uso de memoria | Railway/JVM | Umbral pendiente de definir |
| Conexiones PostgreSQL | Base de datos | Umbral pendiente de definir |
| Espacio disponible | PostgreSQL/Railway | Umbral pendiente de definir |
| Duración de reportes | Logs de exportación | Línea base pendiente |
| Cantidad de filas exportadas | Auditoría de reportes | Máximo de 5.000 |
| Solicitudes concurrentes | JMeter | Capacidad pendiente de determinar |

Los umbrales pendientes deben establecerse después de obtener una línea base. Fijar valores sin conocer los recursos productivos y el comportamiento real podría generar alertas irrelevantes o ignorar riesgos importantes.

### 10.2.3. Frecuencia y responsables

La frecuencia definitiva y los responsables deben ser acordados por el equipo. No se presentan como prácticas ya ejecutadas si no existe evidencia.

| Actividad | Momento recomendado | Responsable propuesto | Estado |
|---|---|---|---|
| Verificación de CI | Antes de desplegar | Integrante encargado del cambio | Aplicable |
| Revisión de /livez y /readyz | Después de cada despliegue | Integrante que realiza el despliegue | Aplicable |
| Revisión de logs | Ante errores o comportamiento inesperado | Equipo técnico | Aplicable |
| Revisión de recursos Railway | Frecuencia por definir | Equipo técnico | Pendiente de formalización |
| Revisión de PostgreSQL | Frecuencia por definir | Responsable técnico designado | Pendiente |
| Pruebas de carga | Antes de incrementos importantes de uso | Equipo técnico | Pendiente |
| Revisión de capacidad | Periodicidad por definir | Equipo del proyecto | Pendiente |
| Simulación de recuperación | Periodicidad por definir | Equipo técnico | Pendiente |

La definición formal debe incluir quién revisa, qué evidencia conserva, cómo se comunica una alerta y cuál es el procedimiento de escalamiento.

### 10.2.4. Procedimiento de atención y mejora

Ante una degradación o incidente de capacidad, se propone el siguiente procedimiento:

1. **Detectar.** Identificar la anomalía mediante logs, métricas, endpoints de salud o reporte de un usuario.
2. **Registrar.** Documentar la operación afectada, momento, síntomas y evidencia disponible.
3. **Clasificar.** Determinar si el problema es funcional, de seguridad, rendimiento, base de datos o infraestructura.
4. **Diagnosticar.** Revisar logs, consultas, recursos, conexiones, bloqueos y cambios recientes.
5. **Contener.** Limitar la operación afectada cuando exista riesgo de inconsistencia.
6. **Corregir.** Aplicar una modificación controlada en código, configuración, consulta o infraestructura.
7. **Validar.** Ejecutar pruebas automatizadas y verificar el comportamiento después del cambio.
8. **Desplegar.** Publicar la solución siguiendo el proceso descrito en el capítulo 9.
9. **Comprobar.** Revisar los endpoints de estado y el flujo funcional afectado.
10. **Documentar.** Registrar la causa, solución, evidencia y acción preventiva.

Las acciones de mejora pueden comprender:

- optimización de consultas;
- incorporación de índices;
- reducción del tamaño de respuestas;
- ajuste de paginación;
- revisión del pool de conexiones;
- optimización de reportes;
- escalamiento de recursos;
- incorporación de réplicas;
- configuración de alertas;
- automatización del despliegue;
- establecimiento de un ambiente staging.

La selección de una medida debe basarse en evidencia. Aumentar recursos sin identificar el cuello de botella puede elevar costos sin resolver el problema.

---

# Lista de evidencias que debe preparar el equipo

Esta lista no forma parte de los capítulos y puede utilizarse como control previo a la entrega:

1. Captura del resultado de las 154 pruebas Java.
2. Captura del resultado de las 22 pruebas JavaScript.
3. Captura del workflow exitoso de GitHub Actions.
4. Captura de Railway con el servicio Minerva y PostgreSQL, sin secretos.
5. Captura de la interfaz ADMIN.
6. Captura de la interfaz ALMACENISTA.
7. Captura de la interfaz VENDEDOR.
8. Captura de la interfaz CLIENTE con catálogo y carrito.
9. Captura de la exportación CSV.
10. Captura del XLSX con las hojas “Movimientos” y “Resumen”.
11. Captura de /livez.
12. Captura de /readyz.
13. Captura del historial de movimientos con filtros.
14. Captura de las migraciones Flyway V1 a V13, si se requiere como anexo.
15. Captura del historial de commits de la rama Diego, si se requiere como anexo.
16. Evidencia de una respuesta HTTP 401 y una respuesta HTTP 403, si se solicita demostrar seguridad.
17. Cuentas de demostración preparadas por rol, comunicadas únicamente por un medio privado.
18. Verificación de que ninguna captura muestre contraseñas, tokens, variables sensibles o datos personales innecesarios.
