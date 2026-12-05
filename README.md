## Consultas implementadas

A continuación se listan las consultas del CEA implementadas en la aplicación. Todas se ejecutan desde la opción **12 (Queries and reports)** del menú y utilizan JDBC puro con `PreparedStatement`.

| N.º | Enunciado / Descripción | Filtros que recibe | Resultado esperado (con datos de prueba) |
| :--- | :--- | :--- | :--- |
| 9 | Conductores de programas musicales | Ninguno | 2 conductores: Carlos Ruiz y María Torres |
| 18 | Programas de una productora por RFC | `CMD210315AB1` | 4 programas, todos de Caribe Media Digital |
| 22 | Emisiones de una radio por nombre | `Caracol Radio` | 5 emisiones (la última es repetición: SI) |
| 25 | Programas y emisiones por radio (agregación) | Ninguno | 4 radios; RCN Radio con 4 programas y 6 emisiones |
| 39 | Encuestas de un programa por nombre | `Noticias del Caribe` | 380 encuestados, 70 rechazos, 18.42 % |
| 47 | Aceptación por tipo de producción | `MUSICAL` | 1690 encuestados, 1420 aprobaciones, 84.02 % |

## Ubicación del modelo de datos y scripts

*   **Diagrama Entidad-Relación (DER):** [`docs/der.md`](https://github.com/ncabarcasp-ctrl/users-management-desktop/blob/main/docs/der.md)
*   **Modelo Relacional:** [`docs/modelo-relacional.md`](https://github.com/ncabarcasp-ctrl/users-management-desktop/blob/main/docs/modelo-relacional.md)
*   **Scripts de base de datos:** [`database/ddl.sql`](https://github.com/ncabarcasp-ctrl/users-management-desktop/blob/main/database/ddl.sql) y [`database/dml.sql`](https://github.com/ncabarcasp-ctrl/users-management-desktop/blob/main/database/dml.sql)

## Configuración y ejecución

Los parámetros necesarios para ejecutar el proyecto (credenciales de base de datos, SMTP, etc.) están documentados en [`docs/configuracion.md`](https://github.com/ncabarcasp-ctrl/users-management-desktop/blob/main/docs/configuracion.md).