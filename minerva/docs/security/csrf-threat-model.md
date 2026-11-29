# Decisión de seguridad: CSRF en la API stateless

## Contexto

Minerva sirve una interfaz web y una API REST desde el mismo origen. La
autenticación de la API utiliza un JWT que el cliente guarda en
`sessionStorage` y adjunta explícitamente como `Authorization: Bearer ...`.
Spring Security está configurado con `SessionCreationPolicy.STATELESS`.

La aplicación no autentica mediante `JSESSIONID`, cookies de sesión ni cookies
JWT. En consecuencia, el navegador no agrega automáticamente la credencial a
una solicitud iniciada desde un sitio tercero, que es la condición que CSRF
aprovecha.

## Decisión

Se mantiene CSRF deshabilitado para la API stateless. Esta es una aceptación
documentada del hallazgo `java/spring-disabled-csrf-protection` de CodeQL, no
una supresión silenciosa.

## Controles compensatorios

- JWT transmitido únicamente en el encabezado `Authorization`.
- Ausencia de cookies de autenticación y de sesiones HTTP con estado.
- Autorización por roles en cada familia de endpoints.
- Respuestas `401` para credenciales ausentes o inválidas y `403` para roles no
  autorizados.
- Tokens no incluidos en URLs, logs ni mensajes de error.
- `sessionStorage` limita la persistencia del token a la pestaña/sesión actual.
- Pruebas de integración que demuestran que el login no emite `Set-Cookie`,
  que una cookie `JSESSIONID` aislada no autentica y que las escrituras
  autenticadas dependen del Bearer token, no de un token CSRF ambiental.

## Riesgo residual

El almacenamiento en navegador mantiene el riesgo de robo de token ante XSS.
Se reduce con validación de entradas, respuestas JSON, política de recursos del
mismo origen y evitando insertar contenido no confiable como HTML.

## Condición de revisión

Esta decisión DEBE revisarse antes de introducir cualquier cookie de
autenticación, sesión HTTP con estado o integración cross-origin que permita
credenciales. En esos escenarios se debe habilitar CSRF y definir una política
CORS explícita por allowlist.
