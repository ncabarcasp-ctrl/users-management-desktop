# Configuración y ejecución

Ninguna credencial se guarda en el repositorio. La aplicación lee cada parámetro primero de una **variable de entorno** y, si no existe, del archivo `src/main/resources/application.properties` (que solo trae valores de ejemplo).

## Parámetros

| Propiedad | Variable de entorno | Para qué sirve |
|---|---|---|
| `db.host` | `DB_HOST` | Servidor de la base de datos |
| `db.port` | `DB_PORT` | Puerto (3306 en MySQL local, 4000 en TiDB Cloud) |
| `db.name` | `DB_NAME` | Nombre de la base |
| `db.username` | `DB_USERNAME` | Usuario |
| `db.password` | `DB_PASSWORD` | Contraseña |
| `db.ssl.mode` | `DB_SSL_MODE` | Modo TLS de Connector/J (`REQUIRED` o `VERIFY_IDENTITY`). Vacío = conexión local sin TLS |
| `smtp.host` | `SMTP_HOST` | Servidor SMTP (Brevo: `smtp-relay.brevo.com`) |
| `smtp.port` | `SMTP_PORT` | Puerto SMTP (587 con STARTTLS) |
| `smtp.username` | `SMTP_USERNAME` | Usuario SMTP |
| `smtp.password` | `SMTP_PASSWORD` | Clave SMTP |
| `smtp.from.address` | `SMTP_FROM_ADDRESS` | Remitente (debe estar verificado en el proveedor) |
| `smtp.from.name` | `SMTP_FROM_NAME` | Nombre del remitente |
| `report.notification.to` | `REPORT_NOTIFICATION_TO` | Cuenta de prueba que recibe la notificación |
| `report.output.dir` | `REPORT_OUTPUT_DIR` | Carpeta de los reportes exportados (por defecto `reports`) |

## Base de datos

1. Crear la base en el servicio relacional externo (TiDB Cloud, Aiven o Supabase). El adaptador JDBC es el mismo si el servicio es compatible con MySQL.
2. Ejecutar [`database/ddl.sql`](../database/ddl.sql) y después [`database/dml.sql`](../database/dml.sql) sobre esa base.
3. Definir las variables `DB_*` con los datos de conexión del servicio.

Esquema: [DER](der.md) y [modelo relacional](modelo-relacional.md).

## Ejecución (PowerShell)

```powershell
$env:DB_HOST = "<host del servicio>"
$env:DB_PORT = "<puerto>"
$env:DB_NAME = "<base>"
$env:DB_USERNAME = "<usuario>"
$env:DB_PASSWORD = "<contraseña>"
$env:DB_SSL_MODE = "VERIFY_IDENTITY"
$env:SMTP_HOST = "smtp-relay.brevo.com"
$env:SMTP_PORT = "587"
$env:SMTP_USERNAME = "<usuario SMTP>"
$env:SMTP_PASSWORD = "<clave SMTP>"
$env:SMTP_FROM_ADDRESS = "<remitente verificado>"
$env:REPORT_NOTIFICATION_TO = "<cuenta de prueba>"
mvn compile exec:java "-Dexec.mainClass=com.jcaa.usersmanagement.Main"
```

Las consultas están en la opción **12. Queries and reports** del menú. Los archivos exportados quedan en la carpeta `reports/`.

## Comportamiento ante fallos

- **Base de datos sin respuesta:** la consulta muestra el error y la consola vuelve al menú principal.
- **Fallo en el correo:** el archivo exportado se conserva; la consola muestra por separado el resultado de la exportación y el estado de la notificación.
