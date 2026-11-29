# Runbook de backup y restauración de PostgreSQL

## Alcance y decisiones

El backup usa `pg_dump --format custom` porque permite validación y restauración
selectiva mediante `pg_restore`. El workflow cifra el archivo con AES-256-CBC,
PBKDF2-SHA256 y 200.000 iteraciones antes de subirlo como artefacto. El hash
SHA-256 detecta corrupción accidental, pero no sustituye una firma autenticada.
Se eligió el formato estructurado nativo
de Spring Boot para logs, evitando agregar un encoder externo.

El artefacto de GitHub es una copia académica y operativa de corto plazo, no
reemplaza la política de backups administrados del proveedor. Para producción se
recomienda activar también backups administrados y recuperación punto en tiempo.

## Secrets del workflow

- `RAILWAY_DATABASE_PUBLIC_URL`: URL pública/TCP de PostgreSQL. No usar la URL
  privada si el runner de GitHub no pertenece a la red de Railway. Debe apuntar
  al proxy permanente verificado y llevar `sslmode=require` como mínimo.
- `BACKUP_ENCRYPTION_PASSWORD`: frase robusta y exclusiva para respaldos.

El proxy TCP queda encendido permanentemente por decisión del usuario. El
endpoint público verificado es `centerbeam.proxy.rlwy.net:17980` hacia el puerto
5432; este dato no contiene credenciales. La URL completa, el usuario y la
contraseña no se escriben en archivos ni documentación: se guardan únicamente
en el secret `RAILWAY_DATABASE_PUBLIC_URL`.

El workflow instala explícitamente `postgresql-client-18`, alineado con
PostgreSQL 18.7 verificado en producción. Las pruebas de integración siguen
usando PostgreSQL 17 de forma aislada; esa versión de prueba no define la del
cliente de backup productivo. `PGSSLMODE=require` es obligatorio para la URL
pública; los scripts solo permiten `prefer` en hosts locales y exigen `require`,
`verify-ca` o `verify-full` en destinos remotos.

El workflow falla si no hay clave de cifrado. Ninguno de los scripts imprime la
URL, el usuario ni la contraseña.

## Programación, RPO y costo

El workflow se ejecuta diariamente a las 07:17 UTC y también admite ejecución
manual. Esto define un RPO **objetivo** máximo de 24 horas; solo puede afirmarse
como cumplido después de observar ejecuciones programadas y probar una
restauración. Los artefactos cifrados se conservan 14 días.

El proxy permanente reduce complejidad operativa, pero amplía la superficie de
red y puede producir egress facturable en Railway. La tarifa y la cuota de
GitHub Actions pueden cambiar; deben revisarse en los paneles de cada proveedor.
TLS, credenciales robustas, rotación y el acceso mínimo al repositorio siguen
siendo obligatorios. No corresponde prometer costo cero.

## Evidencia de ejecución

La ejecución manual `46209330798` finalizó correctamente el 28 de noviembre de
2026 contra el proxy permanente actual. El artefacto contenía un único
`*.dump.enc`, su `*.sha256` y el reporte sanitizado del restore drill, sin dump
plano; el hash coincidió y el archivo usó el sobre cifrado de OpenSSL. Los logs
auditados no contenían marcadores de URL PostgreSQL, `PGPASSWORD` ni nombres de
variables sensibles con sus valores.

## Restore drill automatizado y aislado

Después de crear el backup cifrado, el mismo job inicia un contenedor efímero de
PostgreSQL 18 dentro del runner. El drill verifica el SHA-256, descifra una copia
temporal, exige que la base local esté vacía, ejecuta `pg_restore --exit-on-error`
y comprueba únicamente la presencia de estructura esperada. No publica filas ni
conteos de negocio.

El destino está fijado a `localhost` y usa credenciales descartables definidas
en el workflow. `restore-postgres.ps1` rechaza hosts que parecen productivos y
el job elimina siempre cualquier dump plano temporal mediante un paso
`if: always()`. El artefacto contiene solamente el dump cifrado, su hash y un
reporte JSON sanitizado del drill.

Esta prueba demuestra que el artefacto puede descifrarse y restaurarse en el
entorno efímero de GitHub Actions. **No mide un RTO productivo**, no prueba una
recuperación en Railway y no sustituye un ensayo controlado de recuperación ante
desastres con responsables y tiempos operativos completos.

La ejecución `46209330798` verificó el backup en 11 segundos y el restore drill
en 1 segundo; el job completo duró 54 segundos. Esos tiempos solo describen el
runner y el volumen de esa ejecución. No deben presentarse como RTO productivo.

## Backup local controlado

```powershell
$env:BACKUP_DATABASE_URL = 'postgresql://usuario:clave@localhost:5432/minerva'
$env:MINERVA_BACKUP_ENCRYPTION_PASSWORD = '<clave-de-prueba>'
./scripts/backup-postgres.ps1 -RequireEncryption -RetentionDays 14
```

Cada backup genera el archivo cifrado y un `.sha256`. La retención local elimina
solo archivos `minerva-*.dump*` anteriores al periodo configurado dentro del
directorio de salida.

## Restauración segura

La restauración:

- requiere una confirmación exacta `RESTORE <base>@<host>`;
- bloquea destinos remotos salvo `-AllowRemote`;
- solo admite ambientes declarados `local`, `test` o `staging`;
- rechaza hosts cuyo nombre parezca productivo o Railway;
- exige hash SHA-256 válido;
- exige una base de destino vacía;
- nunca usa `--clean` ni elimina objetos existentes.

Ejemplo sobre una base local aislada:

```powershell
$env:RESTORE_DATABASE_URL = 'postgresql://usuario:clave@localhost:5432/minerva_restore_test'
$env:MINERVA_BACKUP_ENCRYPTION_PASSWORD = '<clave-de-prueba>'
./scripts/restore-postgres.ps1 `
  -BackupPath './minerva/tmp/backups/minerva-minerva-<fecha>.dump.enc' `
  -ConfirmRestore 'RESTORE minerva_restore_test@localhost'
```

Después de restaurar se debe comprobar el historial de Flyway, conteos de tablas
críticas, autenticación, catálogo, pedidos e inventario. Registrar fecha, commit,
RTO observado, backup utilizado y resultado. Un RTO/RPO solo puede declararse
cumplido después de esta prueba.

## Validación sin red

```powershell
./scripts/test-operations-static.ps1
```

Esta validación parsea scripts y revisa guardas esenciales. No contacta una base
de datos, Railway ni ningún host remoto.
