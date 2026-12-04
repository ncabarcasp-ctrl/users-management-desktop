# Diagrama entidad-relación (DER)

Se dibuja solo al abrirlo en GitHub (Mermaid).

```mermaid
erDiagram
    PRODUCTION_COMPANIES ||--|{ COMPANY_PHONES : "tiene"
    PRODUCTION_COMPANIES ||--o{ PEOPLE : "emplea"
    PRODUCTION_COMPANIES ||--o{ PROGRAMS : "produce"
    RADIOS ||--o{ PROGRAMS : "consorcio"
    RADIOS ||--o{ BROADCASTS : "emite"
    PROGRAMS ||--o{ BROADCASTS : "se emite en"
    BROADCASTS ||--o{ SURVEYS : "se encuesta"
    PROGRAMS ||--|{ PROGRAM_STAFF : "tiene personal"
    PEOPLE ||--o{ PROGRAM_STAFF : "participa"
    PROGRAMS ||--o{ PROGRAM_SOURCES : "es resumen de"
    PROGRAMS ||--o{ PROGRAM_SOURCES : "es fuente de"
    PEOPLE ||--o{ HOST_OPERATOR_PREFERENCES : "conductor prefiere"
    PEOPLE ||--o{ HOST_OPERATOR_PREFERENCES : "operador preferido"
    USERS {
        varchar id PK
        varchar name
        varchar email
        varchar password
        enum role
        enum status
        datetime created_at
        datetime updated_at
    }
    RADIOS {
        varchar id PK
        varchar name
        decimal frequency
        enum transmission_type
        datetime created_at
        datetime updated_at
    }
    PRODUCTION_COMPANIES {
        varchar rfc PK
        varchar name
    }
    COMPANY_PHONES {
        varchar company_rfc PK,FK
        varchar phone PK
    }
    PEOPLE {
        varchar national_id PK
        varchar name
        varchar company_rfc FK
    }
    PROGRAMS {
        varchar id PK
        varchar name
        enum genre
        boolean is_summary
        varchar consortium_radio_id FK
        varchar consortium_company_rfc FK
    }
    PROGRAM_SOURCES {
        varchar program_id PK,FK
        varchar source_program_id PK,FK
    }
    PROGRAM_STAFF {
        varchar program_id PK,FK
        varchar person_id PK,FK
        enum role PK
        enum production_type
    }
    HOST_OPERATOR_PREFERENCES {
        varchar host_id PK,FK
        varchar operator_id PK,FK
    }
    BROADCASTS {
        varchar id PK
        varchar program_id FK
        varchar radio_id FK
        date broadcast_date
        time start_time
        int duration_minutes
        boolean is_rerun
    }
    SURVEYS {
        varchar id PK
        varchar broadcast_id FK
        int total_respondents
        int approvals
        int rejections
        int indifferences
    }
```

## Cardinalidades principales

- Una compañía productora tiene uno o más teléfonos, emplea a varias personas y produce varios programas.
- Cada programa pertenece a un consorcio: una radio y una compañía.
- Un programa tiene varias emisiones, y cada emisión ocurre en una radio (un mismo programa puede emitirse por más de una radio).
- Una emisión puede tener encuestas.
- Un programa tiene personal en tres roles; un programa de resumen se relaciona con otros programas (`program_sources`).
- Un conductor puede preferir a varios operadores (`host_operator_preferences`).

> La tabla `users` pertenece a la gestión de usuarios y no se relaciona con las demás.
