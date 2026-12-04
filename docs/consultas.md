# Consultas implementadas

Numeración tomada del listado de consultas del CEA (Ejercicio 7 - Emisoras). Todas se ejecutan con SQL y JDBC (`PreparedStatement`), sin ORM, desde la opción **12. Queries and reports** del menú.

Los resultados esperados corresponden a los datos de prueba de [`database/dml.sql`](../database/dml.sql). Se obtuvieron ejecutando exactamente este SQL.

| N.º | Tipo de consulta |
|---|---|
| 9 | Cruce de tres tablas (persona, personal del programa, programa) con filtro fijo |
| 18 | Cruce de tres tablas con filtro parametrizado |
| 22 | Cruce de tres tablas con filtro parametrizado |
| 25 | Agregación: `COUNT` por radio con `GROUP BY` y `LEFT JOIN` |
| 39 | Agregación: porcentaje con `SUM`, `GROUP BY` y filtro parametrizado |
| 47 | Agregación: porcentaje por género con filtro parametrizado |

## Consulta 9

**Enunciado:** Enumere todos los conductores que han trabajado en programas musicales.

**Filtros que recibe:** Ninguno (el género está fijo en MUSICAL)

**SQL:**

```sql
SELECT DISTINCT p.national_id AS cedula, p.name AS conductor
FROM people p
JOIN program_staff ps ON ps.person_id = p.national_id AND ps.role = 'CONDUCTOR'
JOIN programs pr ON pr.id = ps.program_id
WHERE pr.genre = 'MUSICAL'
ORDER BY p.name
```

**Resultado esperado con los datos de prueba:**

| cedula | conductor |
|---|---|
| 1047456789 | Carlos Ruiz |
| 1047345678 | María Torres |

_2 registro(s)._

## Consulta 18

**Enunciado:** Enumere todos los programas producidos por una compañía productora específica.

**Filtros que recibe:** `company_rfc`: RFC de la compañía (ej. `CMD210315AB1`)

**Valor de prueba:** `CMD210315AB1`

**SQL:**

```sql
SELECT pr.name AS programa, pr.genre AS genero, r.name AS radio, c.name AS compania
FROM programs pr
JOIN production_companies c ON c.rfc = pr.consortium_company_rfc
JOIN radios r ON r.id = pr.consortium_radio_id
WHERE UPPER(c.rfc) = UPPER(?)
ORDER BY pr.name
```

**Resultado esperado con los datos de prueba:**

| programa | genero | radio | compania |
|---|---|---|---|
| Hits del Momento | MUSICAL | RCN Radio | Caribe Media Digital |
| Noticias del Caribe | PERIODISTICO | Caracol Radio | Caribe Media Digital |
| Resumen Semanal | PERIODISTICO | Caracol Radio | Caribe Media Digital |
| Ritmo Tropical | MUSICAL | Tropicana | Caribe Media Digital |

_4 registro(s)._

## Consulta 22

**Enunciado:** Identifique todas las emisiones de programas realizadas por una radio específica.

**Filtros que recibe:** `radio_name`: nombre de la radio (ej. `Caracol Radio`)

**Valor de prueba:** `Caracol Radio`

**SQL:**

```sql
SELECT b.broadcast_date AS fecha, b.start_time AS hora_inicio, b.duration_minutes AS duracion_minutos,
       pr.name AS programa, CASE WHEN b.is_rerun THEN 'SI' ELSE 'NO' END AS repeticion
FROM broadcasts b
JOIN programs pr ON pr.id = b.program_id
JOIN radios r ON r.id = b.radio_id
WHERE LOWER(r.name) = LOWER(?)
ORDER BY b.broadcast_date, b.start_time
```

**Resultado esperado con los datos de prueba:**

| fecha | hora_inicio | duracion_minutos | programa | repeticion |
|---|---|---|---|---|
| 2026-11-02 | 06:00:00 | 60 | Noticias del Caribe | NO |
| 2026-11-03 | 06:00:00 | 60 | Noticias del Caribe | NO |
| 2026-11-04 | 06:00:00 | 60 | Noticias del Caribe | NO |
| 2026-11-08 | 12:00:00 | 30 | Resumen Semanal | NO |
| 2026-11-10 | 21:00:00 | 90 | Deportes al Día | SI |

_5 registro(s)._

## Consulta 25

**Enunciado:** Cuente cuántos programas han sido emitidos en total por cada radio.

**Filtros que recibe:** Ninguno

**SQL:**

```sql
SELECT r.name AS radio, r.transmission_type AS tipo, r.frequency AS frecuencia,
       COUNT(DISTINCT b.program_id) AS programas_emitidos, COUNT(b.id) AS emisiones
FROM radios r
LEFT JOIN broadcasts b ON b.radio_id = r.id
GROUP BY r.id, r.name, r.transmission_type, r.frequency
ORDER BY programas_emitidos DESC, r.name
```

**Resultado esperado con los datos de prueba:**

| radio | tipo | frecuencia | programas_emitidos | emisiones |
|---|---|---|---|---|
| RCN Radio | AM | 780.000 | 4 | 6 |
| Caracol Radio | AM | 1010.000 | 3 | 5 |
| La FM | FM | 94.900 | 3 | 4 |
| Tropicana | FM | 98.500 | 3 | 5 |

_4 registro(s)._

## Consulta 39

**Enunciado:** Encuentre el porcentaje de rechazo para un programa específico.

**Filtros que recibe:** `show_name`: nombre del programa (ej. `Noticias del Caribe`)

**Valor de prueba:** `Noticias del Caribe`

**SQL:**

```sql
SELECT pr.name AS programa, SUM(sv.total_respondents) AS encuestados, SUM(sv.rejections) AS rechazos,
       ROUND(SUM(sv.rejections) * 100.0 / NULLIF(SUM(sv.total_respondents), 0), 2) AS porcentaje_rechazo
FROM surveys sv
JOIN broadcasts b ON b.id = sv.broadcast_id
JOIN programs pr ON pr.id = b.program_id
WHERE LOWER(pr.name) = LOWER(?)
GROUP BY pr.id, pr.name
```

**Resultado esperado con los datos de prueba:**

| programa | encuestados | rechazos | porcentaje_rechazo |
|---|---|---|---|
| Noticias del Caribe | 380 | 70 | 18.42 |

_1 registro(s)._

## Consulta 47

**Enunciado:** Calcule el porcentaje de aprobación para un género de programa específico.

**Filtros que recibe:** `genre`: PERIODISTICO, DEPORTIVO, MUSICAL, CULTURAL o VARIEDADES (ej. `MUSICAL`)

**Valor de prueba:** `MUSICAL`

**SQL:**

```sql
SELECT pr.genre AS genero, SUM(sv.total_respondents) AS encuestados, SUM(sv.approvals) AS aprobaciones,
       ROUND(SUM(sv.approvals) * 100.0 / NULLIF(SUM(sv.total_respondents), 0), 2) AS porcentaje_aprobacion
FROM surveys sv
JOIN broadcasts b ON b.id = sv.broadcast_id
JOIN programs pr ON pr.id = b.program_id
WHERE pr.genre = ?
GROUP BY pr.genre
```

**Resultado esperado con los datos de prueba:**

| genero | encuestados | aprobaciones | porcentaje_aprobacion |
|---|---|---|---|
| MUSICAL | 1690 | 1420 | 84.02 |

_1 registro(s)._
