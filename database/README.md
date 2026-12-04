# Base de datos

Motor: **MySQL 8.0** (instalado localmente). Base: `crud_usuarios`.

| Tabla | Entidad | Adaptador |
|---|---|---|
| `users` | User | `UserRepositoryMySQL` |
| `radios` | Radio (CEA Emisoras) | `RadioRepositoryMySQL` |

Ambos adaptadores usan **JDBC puro** (`PreparedStatement`); no se usa ningún ORM.

## Restaurar el backup

Desde la raíz del proyecto, en PowerShell:

```powershell
mysql -u root -p -e "source database/backup_crud_usuarios.sql"
```
