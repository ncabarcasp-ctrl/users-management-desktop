package com.jcaa.usersmanagement.domain.enums;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.domain.model.ReportParameter;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReportQueryTest {

  @Test
  void everyQueryKeepsTheNumberAndStatementOfTheCaseStudy() {
    for (final ReportQuery query : ReportQuery.values()) {
      assertTrue(query.number() > 0 && query.number() <= 50);
      assertFalse(query.title().isBlank());
      assertTrue(query.statement().endsWith("."));
    }
  }

  @Test
  void queryNumbersAreUnique() {
    final Set<Integer> numbers = new HashSet<>();
    for (final ReportQuery query : ReportQuery.values()) {
      assertTrue(numbers.add(query.number()), "duplicate number " + query.number());
    }
  }

  @Test
  void thereAreAtLeastFiveQueriesAndSomeAreParameterized() {
    assertTrue(ReportQuery.values().length >= 5);
    assertEquals(1, ReportQuery.SHOWS_BY_COMPANY.parameters().size());
    assertTrue(ReportQuery.SHOWS_PER_RADIO.parameters().isEmpty());
  }

  @Test
  void parameterNamesAreUniqueInsideEachQuery() {
    for (final ReportQuery query : ReportQuery.values()) {
      final Set<String> names = new HashSet<>();
      for (final ReportParameter parameter : query.parameters()) {
        assertTrue(names.add(parameter.name()));
      }
    }
  }

  @Test
  void theGenreQueryOffersTheFiveGenresOfTheCase() {
    final ReportParameter genre = ReportQuery.APPROVAL_RATE_BY_GENRE.parameters().get(0);

    assertEquals(5, genre.allowedValues().size());
    assertTrue(genre.allowedValues().contains("VARIEDADES"));
  }
}
