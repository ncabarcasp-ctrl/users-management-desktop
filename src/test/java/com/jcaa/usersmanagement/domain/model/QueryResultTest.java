package com.jcaa.usersmanagement.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class QueryResultTest {

  @Test
  void keepsTitleColumnsAndRows() {
    final QueryResult result =
        new QueryResult("Radios", List.of("name", "frequency"), List.of(List.of("Tropicana", 98.5)));

    assertEquals("Radios", result.title());
    assertEquals(List.of("name", "frequency"), result.columns());
    assertEquals(1, result.rowCount());
  }

  @Test
  void acceptsNullValuesInsideRows() {
    final QueryResult result =
        new QueryResult("Radios", List.of("a", "b"), List.of(Arrays.asList("x", null)));

    assertEquals(null, result.rows().get(0).get(1));
  }

  @Test
  void rejectsRowsWithTheWrongNumberOfValues() {
    assertThrows(
        IllegalArgumentException.class,
        () -> new QueryResult("Radios", List.of("a", "b"), List.of(List.of("only one"))));
  }

  @Test
  void rejectsResultsWithoutColumns() {
    assertThrows(
        IllegalArgumentException.class, () -> new QueryResult("Radios", List.of(), List.of()));
  }

  @Test
  void copiesTheRowsSoLaterChangesDoNotAffectTheResult() {
    final List<Object> row = new ArrayList<>(List.of("x"));
    final List<List<Object>> rows = new ArrayList<>();
    rows.add(row);
    final QueryResult result = new QueryResult("Radios", List.of("a"), rows);

    row.set(0, "changed");
    rows.clear();

    assertEquals(1, result.rowCount());
    assertEquals("x", result.rows().get(0).get(0));
  }

  @Test
  void exposesImmutableRows() {
    final QueryResult result = new QueryResult("Radios", List.of("a"), List.of(List.of("x")));

    assertThrows(UnsupportedOperationException.class, () -> result.rows().add(List.of("y")));
    assertThrows(UnsupportedOperationException.class, () -> result.rows().get(0).set(0, "y"));
  }
}
