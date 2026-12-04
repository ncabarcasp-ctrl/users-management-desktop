package com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository;

import com.jcaa.usersmanagement.application.port.out.ReportQueryPort;
import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception.PersistenceException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ReportQueryRepositoryMySQL implements ReportQueryPort {

  private static final Map<ReportQuery, String> SQL = new EnumMap<>(ReportQuery.class);

  static {
    SQL.put(
        ReportQuery.HOSTS_IN_MUSICAL_SHOWS,
        """
            SELECT DISTINCT p.national_id AS cedula, p.name AS conductor
            FROM people p
            JOIN program_staff ps ON ps.person_id = p.national_id AND ps.role = 'CONDUCTOR'
            JOIN programs pr ON pr.id = ps.program_id
            WHERE pr.genre = 'MUSICAL'
            ORDER BY p.name
            """);
    SQL.put(
        ReportQuery.SHOWS_BY_COMPANY,
        """
            SELECT pr.name AS programa, pr.genre AS genero, r.name AS radio, c.name AS compania
            FROM programs pr
            JOIN production_companies c ON c.rfc = pr.consortium_company_rfc
            JOIN radios r ON r.id = pr.consortium_radio_id
            WHERE UPPER(c.rfc) = UPPER(?)
            ORDER BY pr.name
            """);
    SQL.put(
        ReportQuery.BROADCASTS_BY_RADIO,
        """
            SELECT b.broadcast_date AS fecha, b.start_time AS hora_inicio, b.duration_minutes AS duracion_minutos,
                   pr.name AS programa, CASE WHEN b.is_rerun THEN 'SI' ELSE 'NO' END AS repeticion
            FROM broadcasts b
            JOIN programs pr ON pr.id = b.program_id
            JOIN radios r ON r.id = b.radio_id
            WHERE LOWER(r.name) = LOWER(?)
            ORDER BY b.broadcast_date, b.start_time
            """);
    SQL.put(
        ReportQuery.SHOWS_PER_RADIO,
        """
            SELECT r.name AS radio, r.transmission_type AS tipo, r.frequency AS frecuencia,
                   COUNT(DISTINCT b.program_id) AS programas_emitidos, COUNT(b.id) AS emisiones
            FROM radios r
            LEFT JOIN broadcasts b ON b.radio_id = r.id
            GROUP BY r.id, r.name, r.transmission_type, r.frequency
            ORDER BY programas_emitidos DESC, r.name
            """);
    SQL.put(
        ReportQuery.REJECTION_RATE_BY_SHOW,
        """
            SELECT pr.name AS programa, SUM(sv.total_respondents) AS encuestados, SUM(sv.rejections) AS rechazos,
                   ROUND(SUM(sv.rejections) * 100.0 / NULLIF(SUM(sv.total_respondents), 0), 2) AS porcentaje_rechazo
            FROM surveys sv
            JOIN broadcasts b ON b.id = sv.broadcast_id
            JOIN programs pr ON pr.id = b.program_id
            WHERE LOWER(pr.name) = LOWER(?)
            GROUP BY pr.id, pr.name
            """);
    SQL.put(
        ReportQuery.APPROVAL_RATE_BY_GENRE,
        """
            SELECT pr.genre AS genero, SUM(sv.total_respondents) AS encuestados, SUM(sv.approvals) AS aprobaciones,
                   ROUND(SUM(sv.approvals) * 100.0 / NULLIF(SUM(sv.total_respondents), 0), 2) AS porcentaje_aprobacion
            FROM surveys sv
            JOIN broadcasts b ON b.id = sv.broadcast_id
            JOIN programs pr ON pr.id = b.program_id
            WHERE pr.genre = ?
            GROUP BY pr.genre
            """);
  }

  private final Supplier<Connection> connectionSupplier;

  public ReportQueryRepositoryMySQL(final Supplier<Connection> connectionSupplier) {
    this.connectionSupplier = connectionSupplier;
  }

  static String sqlFor(final ReportQuery query) {
    return SQL.get(query);
  }

  @Override
  public QueryResult execute(final ReportQuery query, final List<String> parameterValues) {
    try (final Connection connection = connectionSupplier.get();
        final PreparedStatement statement = connection.prepareStatement(sqlFor(query))) {
      for (int index = 0; index < parameterValues.size(); index++) {
        statement.setString(index + 1, parameterValues.get(index));
      }
      try (final ResultSet resultSet = statement.executeQuery()) {
        return toQueryResult(query, resultSet);
      }
    } catch (final SQLException exception) {
      throw PersistenceException.becauseReportQueryFailed(query.title(), exception);
    }
  }

  private static QueryResult toQueryResult(final ReportQuery query, final ResultSet resultSet)
      throws SQLException {
    final ResultSetMetaData metaData = resultSet.getMetaData();
    final int columnCount = metaData.getColumnCount();
    final List<String> columns = new ArrayList<>();
    for (int column = 1; column <= columnCount; column++) {
      columns.add(metaData.getColumnLabel(column));
    }
    final List<List<Object>> rows = new ArrayList<>();
    while (resultSet.next()) {
      final List<Object> row = new ArrayList<>();
      for (int column = 1; column <= columnCount; column++) {
        row.add(toValue(resultSet.getObject(column)));
      }
      rows.add(row);
    }
    return new QueryResult(query.title(), columns, rows);
  }

  private static Object toValue(final Object raw) {
    if (raw == null || raw instanceof Number || raw instanceof Boolean || raw instanceof String) {
      return raw;
    }
    return raw.toString();
  }
}
