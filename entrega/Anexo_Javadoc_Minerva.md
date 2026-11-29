# Anexo de documentación Javadoc de Minerva

## Alcance

La documentación Javadoc cubre los paquetes y clases públicas principales de dominio, aplicación, puertos, adaptadores REST, seguridad y observabilidad. Su finalidad es facilitar la revisión de contratos y responsabilidades sin trasladar los 775 archivos generados al informe principal.

## Evidencia reproducible

| Elemento | Evidencia |
|---|---|
| Workflow | `.github/workflows/ci.yml`, job `javadoc` |
| Generador | Maven Javadoc Plugin 3.12.0 |
| Validación | doclint estricto |
| Run | [CI 46231678372](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372) |
| Job | [Javadoc 141248636481](https://github.com/diego1998z/minerva-sistema-distribucion/actions/runs/46231678372/job/141248636481) |
| Artifact | `minerva-javadoc-46231678372` |
| Retención | 30 días |
| Resultado verificado | `index.html` presente; 775 archivos |

## Consulta

1. Abrir el run indicado.
2. Descargar el artifact `minerva-javadoc-46231678372`.
3. Extraer el archivo ZIP en una carpeta local.
4. Abrir `index.html` en el navegador.
5. Navegar por paquetes, clases y métodos públicos.

## Regeneración

Cada push a `main` o Pull Request ejecuta el job de Javadoc. La generación local equivalente es `./minerva/mvnw -f ./minerva/pom.xml -DskipTests javadoc:javadoc`, pero la evidencia oficial se obtiene desde GitHub Actions para conservar fecha, commit y resultado reproducible.

La documentación generada no sustituye los diagramas ni la explicación arquitectónica. Javadoc describe contratos técnicos; el informe final explica decisiones, flujos y relación con la rúbrica.
