# Catálogo demo con imágenes

El catálogo demo está **apagado por defecto**. Para habilitarlo se requieren las dos condiciones:

1. perfil Spring `demo`;
2. `MINERVA_DEMO_CATALOG_ENABLED=true`.

Flyway V11 solo agrega `product.image_path` nullable; no carga datos. El bootstrap crea seis proveedores ficticios y once productos, y registra el stock inicial mediante `stock_receipt` y `stock_entry`. La reejecución reutiliza proveedores por nombre y omite productos ya coincidentes por SKU; un conflicto de nombre o código de barras aborta la transacción. Nunca sobrescribe cambios operativos.

## Unidades y presentaciones del dataset

Cada SKU es una presentación vendible independiente. El bootstrap asigna unidades explícitas tanto en una base nueva como después de V14; no depende del backfill de una instalación existente.

| SKU | Producto | Unidad | Presentación |
|---|---|---|---|
| `ARRO-0001-DEMO` | Arroz Extra | `PAQUETE` | Bolsa de 1 kg |
| `AZUC-0002-DEMO` | Azúcar Rubia | `KG` | A granel |
| `ACEI-0003-DEMO` | Aceite Vegetal | `BOTELLA` | Botella de 1 L |
| `AGUA-0004-DEMO` | Agua Mineral | `BOTELLA` | Botella de 625 ml |
| `CAFE-0005-DEMO` | Café Molido | `PAQUETE` | Paquete de 250 g |
| `LECH-0006-DEMO` | Leche Entera | `CAJA` | Caja de 1 L |
| `DETE-0007-DEMO` | Detergente Floral | `BOTELLA` | Botella |
| `JABO-0008-DEMO` | Jabón Neutro | `UNIDAD` | Barra |
| `PANA-0009-DEMO` | Pañales Bebé | `PAQUETE` | Paquete |
| `GALL-0010-DEMO` | Galletas Vainilla | `PAQUETE` | Paquete |
| `ALIM-0011-DEMO` | Alimento Canino | `KG` | A granel |

Una caja de agua y una botella de agua deben registrarse como SKUs diferentes, cada uno con su precio y stock. El sistema **no convierte automáticamente** cajas en botellas ni sacos en kilogramos. Los detalles de pedido y venta guardan la unidad y presentación usadas en el momento de la operación.

Los contratos HTTP y el ciclo de edición/desactivación de terceros están documentados en [units-and-party-lifecycle.md](units-and-party-lifecycle.md).

Las imágenes viven en `src/main/resources/static/assets/products/`: los once nombres definidos por el dataset más `placeholder.webp`. Son assets WebP generados específicamente para este catálogo, sin marcas ni material de terceros; no dependen de una licencia o descarga externa. Los doce archivos son cuadrados de 1024 px y pesan entre 10 KB y 250 KB. La base solo persiste claves `products/<slug>.webp`; la API publica `/assets/<clave>` y no acepta URLs externas.

## Inicio local

Con PostgreSQL escuchando en `127.0.0.1:5432`, ejecutá desde la raíz del repositorio:

```powershell
.\scripts\start-minerva-demo.ps1
```

El script valida Java 25 y PostgreSQL antes de ejecutar Maven, solicita la contraseña sin mostrarla y prepara el perfil y el catálogo demo solo para el proceso actual. Si el JDK está en otra ubicación:

```powershell
.\scripts\start-minerva-demo.ps1 -JavaHome 'C:\ruta\al\jdk-25'
```

También podés cambiar `-DbUrl` y `-DbUsername`. El script no guarda credenciales y genera un `JWT_SECRET` aleatorio en memoria cuando el proceso no tiene uno configurado.

## Despliegue y rollback

Aplicar las migraciones Flyway y desplegar código/assets con el seed apagado. Activarlo exclusivamente en demo. Para rollback funcional, desactivar la property y retirar UI/bootstrap; las columnas aditivas pueden permanecer sin afectar productos legacy.
