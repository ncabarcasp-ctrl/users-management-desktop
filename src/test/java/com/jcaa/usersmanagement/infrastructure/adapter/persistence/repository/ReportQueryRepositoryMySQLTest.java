package com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception.PersistenceException;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReportQueryRepositoryMySQLTest {

  private static FakeJdbc jdbc(final List<List<Object>> rows, final String failingStep) {
    return new FakeJdbc(List.of("programa", "encuestados"), rows, failingStep);
  }

  @Test
  void bindsTheParametersInOrderAndMapsTheRows() {
    final FakeJdbc fake = jdbc(List.of(List.of("Noticias del Caribe", new BigDecimal("380"))), null);
    final ReportQueryRepositoryMySQL repository = new ReportQueryRepositoryMySQL(fake::connection);

    final QueryResult result =
        repository.execute(ReportQuery.REJECTION_RATE_BY_SHOW, List.of("Noticias del Caribe"));

    assertTrue(fake.log.contains("set:1=Noticias del Caribe"));
    assertEquals(ReportQuery.REJECTION_RATE_BY_SHOW.title(), result.title());
    assertEquals(List.of("programa", "encuestados"), result.columns());
    assertEquals(1, result.rowCount());
    assertEquals(new BigDecimal("380"), result.rows().get(0).get(1));
  }

  @Test
  void runsQueriesWithoutParametersWithoutBindingAnything() {
    final FakeJdbc fake = jdbc(List.of(), null);

    new ReportQueryRepositoryMySQL(fake::connection).execute(ReportQuery.SHOWS_PER_RADIO, List.of());

    assertFalse(fake.log.stream().anyMatch(entry -> entry.startsWith("set:")));
  }

  @Test
  void convertsDatesAndTimesToText() {
    final FakeJdbc fake =
        jdbc(
            List.of(Arrays.asList(java.sql.Date.valueOf("2026-11-02"), java.sql.Time.valueOf("06:00:00"))),
            null);

    final QueryResult result =
        new ReportQueryRepositoryMySQL(fake::connection)
            .execute(ReportQuery.BROADCASTS_BY_RADIO, List.of("Caracol Radio"));

    assertEquals("2026-11-02", result.rows().get(0).get(0));
    assertEquals("06:00:00", result.rows().get(0).get(1));
  }

  @Test
  void keepsNullsAndNumbers() {
    final FakeJdbc fake = jdbc(List.of(Arrays.asList(null, 7L)), null);

    final QueryResult result =
        new ReportQueryRepositoryMySQL(fake::connection).execute(ReportQuery.SHOWS_PER_RADIO, List.of());

    assertEquals(null, result.rows().get(0).get(0));
    assertEquals(7L, result.rows().get(0).get(1));
  }

  @Test
  void closesTheResultSetTheStatementAndTheConnection() {
    final FakeJdbc fake = jdbc(List.of(), null);

    new ReportQueryRepositoryMySQL(fake::connection).execute(ReportQuery.SHOWS_PER_RADIO, List.of());

    final List<String> closings = fake.log.stream().filter(entry -> entry.startsWith("close:")).toList();
    assertEquals(List.of("close:resultSet", "close:statement", "close:connection"), closings);
  }

  @Test
  void wrapsQueryFailuresAndStillClosesTheConnection() {
    final FakeJdbc fake = jdbc(List.of(), "executeQuery");
    final ReportQueryRepositoryMySQL repository = new ReportQueryRepositoryMySQL(fake::connection);

    final PersistenceException error =
        assertThrows(
            PersistenceException.class,
            () -> repository.execute(ReportQuery.SHOWS_PER_RADIO, List.of()));

    assertTrue(error.getMessage().contains(ReportQuery.SHOWS_PER_RADIO.title()));
    assertEquals("Communications link failure", error.getCause().getMessage());
    assertTrue(fake.log.contains("close:connection"));
  }

  @Test
  void wrapsFailuresPreparingTheStatement() {
    final FakeJdbc fake = jdbc(List.of(), "prepare");
    final ReportQueryRepositoryMySQL repository = new ReportQueryRepositoryMySQL(fake::connection);

    assertThrows(
        PersistenceException.class, () -> repository.execute(ReportQuery.SHOWS_PER_RADIO, List.of()));
  }

  @Test
  void letsConnectionErrorsFromTheSupplierPropagate() {
    final ReportQueryRepositoryMySQL repository =
        new ReportQueryRepositoryMySQL(
            () -> {
              throw new IllegalStateException("remote database unreachable");
            });

    final IllegalStateException error =
        assertThrows(
            IllegalStateException.class,
            () -> repository.execute(ReportQuery.SHOWS_PER_RADIO, List.of()));
    assertEquals("remote database unreachable", error.getMessage());
  }

  @Test
  void everyQueryHasSqlWithOnePlaceholderPerDeclaredParameter() {
    for (final ReportQuery query : ReportQuery.values()) {
      final String sql = ReportQueryRepositoryMySQL.sqlFor(query);
      assertNotNull(sql, "missing SQL for " + query);
      final long placeholders = sql.chars().filter(character -> character == '?').count();
      assertEquals(query.parameters().size(), (int) placeholders, query.name());
    }
  }

  @Test
  void parameterizedQueriesNeverEmbedUserValuesInTheSql() {
    for (final ReportQuery query : ReportQuery.values()) {
      final String sql = ReportQueryRepositoryMySQL.sqlFor(query).toLowerCase();
      assertFalse(sql.contains("caracol radio"));
      assertFalse(sql.contains("noticias del caribe"));
    }
  }

  @Test
  void theCaseStudyQueriesIncludeJoinsAndAggregations() {
    assertTrue(ReportQueryRepositoryMySQL.sqlFor(ReportQuery.SHOWS_BY_COMPANY).contains("JOIN"));
    assertTrue(ReportQueryRepositoryMySQL.sqlFor(ReportQuery.SHOWS_PER_RADIO).contains("COUNT("));
    assertTrue(ReportQueryRepositoryMySQL.sqlFor(ReportQuery.REJECTION_RATE_BY_SHOW).contains("GROUP BY"));
  }
}
