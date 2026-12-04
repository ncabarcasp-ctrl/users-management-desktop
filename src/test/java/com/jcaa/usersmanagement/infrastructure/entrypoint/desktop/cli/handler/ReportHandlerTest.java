package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.handler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.application.port.in.ExecuteReportQueryUseCase;
import com.jcaa.usersmanagement.application.port.in.ExportReportUseCase;
import com.jcaa.usersmanagement.application.port.in.NotifyReportUseCase;
import com.jcaa.usersmanagement.application.service.dto.command.ExecuteReportQueryCommand;
import com.jcaa.usersmanagement.application.service.dto.result.ExportedReport;
import com.jcaa.usersmanagement.application.service.dto.result.NotificationStatus;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.exception.InvalidReportParameterException;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.exception.PersistenceException;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io.ConsoleIO;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io.QueryResultPrinter;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.ReportController;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReportHandlerTest {

  private final List<Map<String, String>> receivedParameters = new ArrayList<>();
  private final List<String> notifications = new ArrayList<>();
  private RuntimeException queryFailure;
  private RuntimeException exportFailure;
  private NotificationStatus notificationStatus;

  @BeforeEach
  void setUp() {
    queryFailure = null;
    exportFailure = null;
    notificationStatus = NotificationStatus.sent("test@example.com");
  }

  private String run(final String input) {
    final ExecuteReportQueryUseCase execute =
        (ExecuteReportQueryCommand command) -> {
          receivedParameters.add(command.parameters());
          if (queryFailure != null) {
            throw queryFailure;
          }
          return new QueryResult(
              command.query().title(),
              List.of("programa", "porcentaje"),
              List.of(List.of("Noticias del Caribe", new BigDecimal("18.42"))));
        };
    final ExportReportUseCase export =
        command -> {
          if (exportFailure != null) {
            throw exportFailure;
          }
          return new ExportedReport(
              Path.of("reports", "report." + command.format().extension()),
              command.format(),
              command.result().rowCount());
        };
    final NotifyReportUseCase notify =
        command -> {
          notifications.add(command.queryName() + "|" + command.format() + "|" + command.recordCount());
          return notificationStatus;
        };
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
    final ConsoleIO console = new ConsoleIO(new Scanner(input), out);
    new ReportHandler(
            new ReportController(execute, export, notify), console, new QueryResultPrinter(console))
        .handle();
    return bytes.toString(StandardCharsets.UTF_8);
  }

  @Test
  void runsExportsAndNotifiesInOneFlow() {
    final String output = run("25\n3\ny\n");

    assertTrue(output.contains("Porcentaje de rechazo") || output.contains("Programas emitidos por cada radio"));
    assertTrue(output.contains("Noticias del Caribe"));
    assertTrue(output.contains("Export: OK (1 records)"));
    assertTrue(output.contains("Notification: SENT to test@example.com"));
    assertEquals(List.of("Programas emitidos por cada radio|PDF|1"), notifications);
  }

  @Test
  void asksForTheParametersOfTheQuery() {
    run("18\nCMD210315AB1\n0\n");

    assertEquals(List.of(Map.of("company_rfc", "CMD210315AB1")), receivedParameters);
  }

  @Test
  void showsTheAllowedValuesOfChoiceParameters() {
    final String output = run("47\nmusical\n0\n");

    assertTrue(output.contains("[PERIODISTICO, DEPORTIVO, MUSICAL, CULTURAL, VARIEDADES]"));
    assertEquals(List.of(Map.of("genre", "musical")), receivedParameters);
  }

  @Test
  void reportsADatabaseFailureAndReturnsToTheMenuWithoutOfferingTheExport() {
    queryFailure =
        PersistenceException.becauseReportQueryFailed(
            "Programas emitidos por cada radio", new SQLException("Communications link failure"));

    final String output = run("25\n");

    assertTrue(output.contains("The query could not be completed"));
    assertTrue(output.contains("Communications link failure"));
    assertTrue(output.contains("Returning to the main menu"));
    assertFalse(output.contains("Export format"));
  }

  @Test
  void reportsInvalidInputWithoutBlamingTheDatabase() {
    queryFailure = InvalidReportParameterException.becauseValueIsNotAllowed("Género", "TERROR", "MUSICAL");

    final String output = run("47\nTERROR\n");

    assertTrue(output.contains("Invalid input"));
    assertFalse(output.contains("could not be completed"));
  }

  @Test
  void reportsAnExportFailureAndDoesNotOfferTheEmail() {
    exportFailure = ReportExportException.becauseWriteFailed("PDF", new RuntimeException("disk full"));

    final String output = run("25\n3\n");

    assertTrue(output.contains("Export: FAILED"));
    assertTrue(output.contains("disk full"));
    assertFalse(output.contains("Send a notification email"));
    assertTrue(notifications.isEmpty());
  }

  @Test
  void showsTheEmailFailureSeparatelyAndKeepsTheFile() {
    notificationStatus = NotificationStatus.failed("test@example.com", "535 Authentication failed");

    final String output = run("25\n2\ny\n");

    assertTrue(output.contains("Export: OK"));
    assertTrue(output.contains("Notification: FAILED - 535 Authentication failed"));
    assertTrue(output.contains("The exported file was kept"));
  }

  @Test
  void doesNotSendTheEmailWhenTheUserAnswersNo() {
    final String output = run("25\n1\nn\n");

    assertTrue(output.contains("Export: OK"));
    assertFalse(output.contains("Notification:"));
    assertTrue(notifications.isEmpty());
  }

  @Test
  void letsTheUserSkipTheExport() {
    final String output = run("25\n0\n");

    assertFalse(output.contains("Export: OK"));
    assertFalse(output.contains("Send a notification email"));
  }

  @Test
  void goesBackWhenTheUserTypesZeroOrAnUnknownNumber() {
    assertFalse(run("0\n").contains("Export format"));
    assertTrue(run("99\n").contains("There is no query with that number."));
    assertTrue(receivedParameters.isEmpty());
  }

  @Test
  void listsEveryQueryWithItsNumber() {
    final String output = run("0\n");

    for (final ReportQuery query : ReportQuery.values()) {
      assertTrue(output.contains("[" + query.number() + "] " + query.title()));
    }
  }

  @Test
  void acceptsSpanishAffirmativeAnswers() {
    run("25\n1\nsí\n");

    assertEquals(1, notifications.size());
  }
}
