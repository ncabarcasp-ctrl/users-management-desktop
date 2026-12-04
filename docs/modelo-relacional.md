# Modelo relacional

Motor: MySQL 8.0 / TiDB Cloud (compatible con MySQL). Las claves primarias van en **negrita** y las foráneas se indican con `→`.

Fuente de verdad: [`database/ddl.sql`](../database/ddl.sql). Si cambia el esquema, se actualizan este documento y el [DER](der.md).

- `users` ( **id**, name, email, password, role, status, created_at, updated_at )
- `radios` ( **id**, name, frequency, transmission_type, created_at, updated_at )
- `production_companies` ( **rfc**, name )
- `company_phones` ( **company_rfc** → production_companies.rfc, **phone** )
- `people` ( **national_id**, name, company_rfc → production_companies.rfc )
- `programs` ( **id**, name, genre, is_summary, consortium_radio_id → radios.id, consortium_company_rfc → production_companies.rfc )
- `program_sources` ( **program_id** → programs.id, **source_program_id** → programs.id )
- `program_staff` ( **program_id** → programs.id, **person_id** → people.national_id, **role**, production_type )
- `host_operator_preferences` ( **host_id** → people.national_id, **operator_id** → people.national_id )
- `broadcasts` ( **id**, program_id → programs.id, radio_id → radios.id, broadcast_date, start_time, duration_minutes, is_rerun )
- `surveys` ( **id**, broadcast_id → broadcasts.id, total_respondents, approvals, rejections, indifferences )

## Reglas del CEA y dónde se garantizan

| Regla del CEA | Mecanismo en el esquema |
|---|---|
| Una compañía se identifica por su RFC y su nombre no se repite | `production_companies.rfc` es PK y `name` es UNIQUE |
| Una persona trabaja en una sola compañía | `people.company_rfc` es una sola FK NOT NULL |
| Un programa lo produce un único consorcio (radio + compañía) | `programs.consortium_radio_id` y `programs.consortium_company_rfc` NOT NULL |
| Un programa de resumen toma notas de otros programas | tabla `program_sources` (un programa no puede ser su propia fuente: CHECK) |
| El tipo de producción solo aplica a los productores | CHECK `chk_program_staff_type` en `program_staff` |
| Una encuesta cierra: aprobaciones + rechazos + indiferencias = total | CHECK `chk_surveys_total` en `surveys` |
| Cada programa tiene al menos un conductor, un operador y un productor | No se puede expresar solo con DDL: lo garantiza el dominio (`Programa`) y los datos de prueba lo cumplen |
