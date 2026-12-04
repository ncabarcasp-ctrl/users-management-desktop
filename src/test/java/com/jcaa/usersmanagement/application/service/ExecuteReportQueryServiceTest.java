package com.jcaa.usersmanagement.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.jcaa.usersmanagement.application.port.out.ReportQueryPort;
import com.jcaa.usersmanagement.application.service.dto.command.ExecuteReportQueryCommand;
import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.exception.InvalidReportParameterException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExecuteReportQueryServiceTest {

  private ReportQuery receivedQuery;
  private List<String> receivedValues;
  private ExecuteReportQueryService service;

  @BeforeEach
  void setUp() {
    final ReportQueryPort fakePort =
        (query, values) -> {
          receivedQuery = query;
          receivedValues = values;
          return new QueryResult(query.title(), List.of("c"), List.of(List.of("v")));
        };
    service = new ExecuteReportQueryService(fakePort);
  }

  @Test
  void passesTheNormalizedValuesToThePort() {
    final QueryResult result =
        service.execute(
            new ExecuteReportQueryCommand(
                ReportQuery.BROADCASTS_BY_RADIO, Map.of("radio_name", "  Tropicana ")));

    assertEquals(ReportQuery.BROADCASTS_BY_RADIO, receivedQuery);
    assertEquals(List.of("Tropicana"), receivedValues);
    assertEquals(1, result.rowCount());
  }

  @Test
  void canonicalizesChoiceValues() {
    service.execute(
        new ExecuteReportQueryCommand(ReportQuery.APPROVAL_RATE_BY_GENRE, Map.of("genre", "musical")));

    assertEquals(List.of("MUSICAL"), receivedValues);
  }

  @Test
  void runsQueriesWithoutParametersWithAnEmptyList() {
    service.execute(new ExecuteReportQueryCommand(ReportQuery.SHOWS_PER_RADIO, Map.of()));

    assertEquals(List.of(), receivedValues);
  }

  @Test
  void rejectsMissingParametersBeforeReachingThePort() {
    assertThrows(
        InvalidReportParameterException.class,
        () -> service.execute(new ExecuteReportQueryCommand(ReportQuery.SHOWS_BY_COMPANY, Map.of())));
    assertEquals(null, receivedQuery);
  }

  @Test
  void rejectsGenresOutsideTheList() {
    assertThrows(
        InvalidReportParameterException.class,
        () ->
            service.execute(
                new ExecuteReportQueryCommand(
                    ReportQuery.APPROVAL_RATE_BY_GENRE, Map.of("genre", "TERROR"))));
  }
}
