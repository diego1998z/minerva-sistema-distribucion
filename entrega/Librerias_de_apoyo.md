# Librerías de apoyo utilizadas en la implementación

## Propósito y alcance

Minerva incorpora Google Guava, Apache POI, Apache Commons CSV y Logback dentro de una funcionalidad real del sistema: la exportación auditada de movimientos de inventario en formatos XLSX y CSV. Estas bibliotecas participan directamente en la generación, organización, protección y trazabilidad de los reportes; por tanto, no se incluyen como dependencias decorativas, sino como componentes que mejoran la eficiencia y la funcionalidad del producto.

Las bibliotecas de generación de archivos se encuentran aisladas en adaptadores de infraestructura, respetando la arquitectura hexagonal. Los casos de uso dependen de puertos y no de implementaciones concretas de CSV o Excel. Además, la solución aplica controles básicos de seguridad: neutralización de fórmulas, límite de 5.000 movimientos por exportación, cierre automático de recursos y exclusión de contraseñas, tokens JWT, secretos y contenido completo de los reportes en los registros de ejecución.

## Resumen de las bibliotecas

| Biblioteca | Versión | Aplicación en Minerva | Seguridad aplicada |
|---|---:|---|---|
| Google Guava | 33.7.2-jre | Matriz de resumen por producto y origen | Procesamiento de datos autorizados y acotados |
| Apache POI OOXML | 6.0.0 | Generación XLSX con hojas `Movimientos` y `Resumen` | Sanitización de fórmulas y cierre de recursos |
| Apache Commons CSV | 1.14.1 | Generación de reportes CSV | Escape automático y neutralización de fórmulas |
| Logback | 1.5.21 | Registro estructurado de exportaciones y errores | Exclusión de credenciales, JWT y contenido sensible |

**Nota sobre Logback.** La versión es administrada por Spring Boot 4.0.0. La aplicación utiliza la fachada SLF4J y evita declarar una dependencia directa duplicada.

## 1 Google Guava

Google Guava se utiliza en el adaptador de reportes Excel para construir una estructura bidimensional que resume cantidades por producto y origen del movimiento. La clase principal es `ExcelInventoryReportAdapter`, ubicada en la capa de infraestructura.

### Dependencia Maven

```xml
<dependency>
    <groupId>com.google.guava</groupId>
    <artifactId>guava</artifactId>
    <version>${guava.version}</version>
</dependency>
```

### Aplicación en el código

```java
Table<String, String, BigDecimal> summary =
        HashBasedTable.create();

BigDecimal current = summary.get(product, source);
summary.put(product, source,
        quantity.add(current == null
                ? BigDecimal.ZERO : current));
```

### Beneficios y seguridad

- Evita estructuras de mapas anidados y reduce complejidad accidental.
- Facilita la agregación por producto y origen para la hoja `Resumen`.
- Trabaja únicamente con movimientos obtenidos después de aplicar autorización y filtros.
- La exportación se limita a 5.000 movimientos y los textos se sanitizan antes de llegar al archivo.

### Prueba asociada

`ExcelInventoryReportAdapterTest`, mediante el caso `writesTypedDetailAndGuavaSummaryWithMatchingTotals`, verifica que el resumen generado coincida con los movimientos detallados.

## 2 Apache POI

Apache POI OOXML genera los archivos XLSX de inventario. El adaptador crea las hojas `Movimientos` y `Resumen`, asigna tipos correctos a fechas y cantidades, aplica estilos y entrega un archivo binario compatible con Microsoft Excel.

### Dependencia Maven

```xml
<dependency>
    <groupId>org.apache.poi</groupId>
    <artifactId>poi-ooxml</artifactId>
    <version>${apache-poi.version}</version>
</dependency>
```

### Aplicación en el código

```java
try (XSSFWorkbook workbook = new XSSFWorkbook();
     ByteArrayOutputStream output = new ByteArrayOutputStream()) {
    Styles styles = styles(workbook);
    writeDetail(workbook, safeRows, styles);
    writeSummary(workbook, safeRows, styles);
    workbook.write(output);
}
```

### Beneficios y seguridad

- Genera un XLSX válido con información detallada y consolidada.
- Escribe fechas y cantidades con tipos de celda adecuados.
- Utiliza `try-with-resources` para cerrar el libro y el flujo de salida incluso ante errores.
- Neutraliza fórmulas antes de escribir contenido controlado por datos.
- Evita archivos excesivos mediante el límite de 5.000 movimientos.

### Prueba asociada

```java
assertEquals(2, workbook.getNumberOfSheets());
assertEquals("Movimientos", workbook.getSheetAt(0).getSheetName());
assertEquals("Resumen", workbook.getSheetAt(1).getSheetName());
```

![Dependencias Maven de Guava Apache POI y Apache Commons CSV](evidencias/librerias-apoyo/figura-1-dependencias-maven.png)

*Figura 1. Dependencias de apoyo incorporadas en el proyecto Minerva mediante Maven.*  
*Fuente: Elaboración propia a partir del código fuente de Minerva.*

![Uso de Apache POI y Google Guava con prueba automatizada](evidencias/librerias-apoyo/figura-2-poi-guava-prueba.png)

*Figura 2. Generación del reporte XLSX y resumen matricial mediante Apache POI y Google Guava.*  
*Fuente: Elaboración propia a partir del código fuente de Minerva.*

## 3 Apache Commons CSV

Apache Commons CSV se utiliza en `CsvInventoryReportAdapter` para producir archivos con cabeceras estables y campos correctamente escapados. La biblioteca evita construir líneas mediante concatenaciones manuales, lo que reduce errores cuando los valores contienen comas, comillas o saltos de línea.

### Dependencia Maven

```xml
<dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-csv</artifactId>
    <version>${commons-csv.version}</version>
</dependency>
```

### Aplicación en el código

```java
try (StringWriter output = new StringWriter();
     CSVPrinter printer = new CSVPrinter(output,
             CSVFormat.DEFAULT.builder()
                     .setHeader(ReportFileSupport.DETAIL_HEADERS)
                     .get())) {
    for (InventoryReportRow row : safeRows) {
        printer.printRecord(values(row));
    }
}
```

### Neutralización de fórmulas

`SpreadsheetFormulaSanitizer` inspecciona el primer carácter significativo de cada valor. Si detecta un signo utilizado por las hojas de cálculo para iniciar fórmulas, antepone una comilla simple y obliga a tratar el contenido como texto.

```java
if (firstSignificantCharacter == '='
        || firstSignificantCharacter == '+'
        || firstSignificantCharacter == '-'
        || firstSignificantCharacter == '@') {
    return "'" + value;
}
return value;
```

### Beneficios y pruebas

- Genera CSV interoperables con cabeceras uniformes.
- Escapa automáticamente caracteres especiales.
- Neutraliza contenido que podría interpretarse como una fórmula.
- `CsvInventoryReportAdapterTest` verifica estructura y contenido del reporte.
- `SpreadsheetFormulaSanitizerTest` verifica valores peligrosos y valores seguros.

![Uso de Apache Commons CSV y neutralización de fórmulas](evidencias/librerias-apoyo/figura-3-commons-csv-sanitizacion.png)

*Figura 3. Generación segura de archivos CSV mediante Apache Commons CSV y neutralización de fórmulas.*  
*Fuente: Elaboración propia a partir del código fuente de Minerva.*

## 4 Logback

Logback es el motor de registro administrado por Spring Boot y se utiliza a través de SLF4J. `InventoryReportService` registra metadatos operativos de cada exportación para apoyar la trazabilidad, la observabilidad y el diagnóstico de fallos sin almacenar el contenido completo del archivo.

### Integración con Spring Boot

Spring Boot Starter Logging aporta SLF4J y Logback Classic. Mantener la versión bajo la gestión de dependencias de Spring Boot evita duplicaciones e incompatibilidades entre implementaciones de logging.

### Aplicación en el código

```java
private static final Logger log =
        LoggerFactory.getLogger(InventoryReportService.class);

log.info(
    "inventory_report_export exportId={} actor={} "
        + "format={} rows={} durationMs={} outcome={}",
    exportId, actor, format, rows, durationMs, outcome);
```

### Metadata registrada

- Identificador de correlación de la exportación.
- Actor técnico responsable de la operación.
- Formato CSV o XLSX.
- Cantidad de filas, duración y resultado `SUCCESS` o `FAILED`.

### Consideraciones de seguridad

Los mensajes no incluyen contraseñas, tokens JWT, `JWT_SECRET`, `DB_PASSWORD`, cadenas de conexión, bytes del archivo ni contenido completo de las filas. La estrategia registra solamente metadatos necesarios para diagnosticar y auditar la operación.

### Prueba asociada

`InventoryReportServiceTest` recorre los caminos satisfactorios y fallidos del servicio y verifica la coordinación entre generación, auditoría y manejo de errores. La evidencia de Logback se complementa con una captura de la salida de ejecución que no exponga secretos.

![Registro estructurado con SLF4J Logback y salida local real](evidencias/librerias-apoyo/figura-4-logback-ejecucion.png)

*Figura 4. Registro estructurado y seguro de exportaciones mediante SLF4J y Logback.*  
*Fuente: Elaboración propia a partir del código fuente de Minerva.*

## Trazabilidad entre biblioteca, código y prueba

| Biblioteca | Archivo principal | Función | Seguridad | Prueba |
|---|---|---|---|---|
| Guava | `ExcelInventoryReportAdapter` | Matriz producto por origen | Datos autorizados y acotados | `ExcelInventoryReportAdapterTest` |
| Apache POI | `ExcelInventoryReportAdapter` | Generación XLSX | Sanitización, límite y cierre | `ExcelInventoryReportAdapterTest` |
| Commons CSV | `CsvInventoryReportAdapter` | Generación CSV | Escape y neutralización | `CsvInventoryReportAdapterTest` y `SpreadsheetFormulaSanitizerTest` |
| Logback | `InventoryReportService` | Logs correlacionados | Sin secretos, JWT ni filas | `InventoryReportServiceTest` y salida de ejecución |

## Conclusión

La implementación demuestra un uso integrado y funcional de las bibliotecas solicitadas. Apache POI genera archivos XLSX con información detallada y resumida; Google Guava facilita la construcción de una matriz de agregación por producto y origen; Apache Commons CSV genera archivos interoperables aplicando escape seguro; y Logback registra metadatos operativos para facilitar la trazabilidad y el diagnóstico. La seguridad se refuerza mediante la neutralización de fórmulas, el límite de 5.000 movimientos, el cierre automático de recursos y la exclusión de credenciales, tokens y contenido sensible de los registros.

**Aclaración sobre Apache JMeter.** JMeter se utiliza externamente para realizar pruebas funcionales y de rendimiento. No forma parte del criterio de librerías de apoyo incorporadas al código Java.
