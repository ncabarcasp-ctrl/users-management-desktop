package com.jcaa.usersmanagement.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.domain.exception.InvalidReportParameterException;
import org.junit.jupiter.api.Test;

class ReportParameterTest {

  @Test
  void textParameterTrimsTheValue() {
    assertEquals("Tropicana", ReportParameter.text("radio_name", "Radio").normalize("  Tropicana "));
  }

  @Test
  void rejectsBlankOrNullValues() {
    final ReportParameter parameter = ReportParameter.text("radio_name", "Radio");

    assertThrows(InvalidReportParameterException.class, () -> parameter.normalize(null));
    assertThrows(InvalidReportParameterException.class, () -> parameter.normalize("   "));
  }

  @Test
  void choiceParameterReturnsTheCanonicalValueIgnoringCase() {
    final ReportParameter parameter = ReportParameter.choice("genre", "Género", "MUSICAL", "DEPORTIVO");

    assertEquals("DEPORTIVO", parameter.normalize(" deportivo "));
    assertTrue(parameter.isChoice());
  }

  @Test
  void choiceParameterRejectsValuesOutsideTheList() {
    final ReportParameter parameter = ReportParameter.choice("genre", "Género", "MUSICAL", "DEPORTIVO");

    final InvalidReportParameterException error =
        assertThrows(InvalidReportParameterException.class, () -> parameter.normalize("OTRO"));
    assertTrue(error.getMessage().contains("MUSICAL, DEPORTIVO"));
  }

  @Test
  void textParameterIsNotAChoice() {
    assertFalse(ReportParameter.text("a", "A").isChoice());
  }
}
