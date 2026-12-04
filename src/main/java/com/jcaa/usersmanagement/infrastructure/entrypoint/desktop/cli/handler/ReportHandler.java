package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.handler;

import com.jcaa.usersmanagement.application.service.dto.result.ExportedReport;
import com.jcaa.usersmanagement.application.service.dto.result.NotificationStatus;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.exception.DomainException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import com.jcaa.usersmanagement.domain.model.ReportParameter;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io.ConsoleIO;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io.QueryResultPrinter;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.ReportController;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class ReportHandler implements OperationHandler {

  private static final Set<String> YES = Set.of("y", "yes", "s", "si", "sí");
  private static final int MAX_DETAIL_LENGTH = 240;

  private final ReportController controller;
  private final ConsoleIO console;
  private final QueryResultPrinter printer;

  public ReportHandler(
      final ReportController controller, final ConsoleIO console, final QueryResultPrinter printer) {
    this.controller = controller;
    this.console = console;
    this.printer = printer;
  }

  @Override
  public void handle() {
    final Optional<ReportQuery> query = chooseQuery();
    if (query.isEmpty()) {
      return;
    }
    final Map<String, String> parameters = askParameters(query.get());
    final Optional<QueryResult> result = runQuery(query.get(), parameters);
    if (result.isEmpty()) {
      return;
    }
    printer.print(result.get());
    final Optional<ReportFormat> format = chooseFormat();
    if (format.isEmpty()) {
      return;
    }
    final Optional<ExportedReport> exported = export(result.get(), format.get());
    if (exported.isEmpty()) {
      return;
    }
    if (confirm("  Send a notification email? (y/n): ")) {
      notifyReport(exported.get(), result.get().title());
    }
  }

  private Optional<ReportQuery> chooseQuery() {
    console.println();
    console.println("  Queries of the case study");
    for (final ReportQuery query : controller.availableQueries()) {
      console.printf("    [%d] %s%n", query.number(), query.title());
    }
    final int number = console.readInt("\n  Query number (0 to go back): ");
    if (number == 0) {
      return Optional.empty();
    }
    for (final ReportQuery query : controller.availableQueries()) {
      if (query.number() == number) {
        console.println("  " + query.statement());
        return Optional.of(query);
      }
    }
    console.println("  There is no query with that number.");
    return Optional.empty();
  }

  private Map<String, String> askParameters(final ReportQuery query) {
    final Map<String, String> values = new LinkedHashMap<>();
    for (final ReportParameter parameter : query.parameters()) {
      final String options =
          parameter.isChoice() ? " [" + String.join(", ", parameter.allowedValues()) + "]" : "";
      values.put(parameter.name(), console.readRequired("  " + parameter.label() + options + ": "));
    }
    return values;
  }

  private Optional<QueryResult> runQuery(
      final ReportQuery query, final Map<String, String> parameters) {
    try {
      return Optional.of(controller.runQuery(query, parameters));
    } catch (final DomainException exception) {
      console.println("  Invalid input: " + exception.getMessage());
    } catch (final RuntimeException exception) {
      console.println("  The query could not be completed: " + describe(exception));
      console.println("  Check the database connection and try again. Returning to the main menu.");
    }
    return Optional.empty();
  }

  private Optional<ReportFormat> chooseFormat() {
    console.println();
    console.println("  Export format");
    console.println("    [1] JSON");
    console.println("    [2] Excel (.xlsx)");
    console.println("    [3] PDF");
    console.println("    [0] Do not export");
    final int option = console.readInt("  Option: ");
    return switch (option) {
      case 1 -> Optional.of(ReportFormat.JSON);
      case 2 -> Optional.of(ReportFormat.EXCEL);
      case 3 -> Optional.of(ReportFormat.PDF);
      default -> Optional.empty();
    };
  }

  private Optional<ExportedReport> export(final QueryResult result, final ReportFormat format) {
    try {
      final ExportedReport exported = controller.exportResult(result, format);
      console.println("  Export: OK (" + exported.recordCount() + " records)");
      console.println("  File: " + exported.file().toAbsolutePath());
      return Optional.of(exported);
    } catch (final RuntimeException exception) {
      console.println("  Export: FAILED - " + describe(exception));
      return Optional.empty();
    }
  }

  private void notifyReport(final ExportedReport exported, final String queryName) {
    final NotificationStatus status =
        controller.notifyReport(queryName, exported.format(), exported.recordCount());
    if (status.sent()) {
      console.println("  Notification: SENT to " + status.recipient());
    } else {
      console.println("  Notification: FAILED - " + abbreviate(status.detail()));
      console.println("  The exported file was kept: " + exported.file().toAbsolutePath());
    }
  }

  private boolean confirm(final String prompt) {
    return YES.contains(console.readRequired(prompt).toLowerCase());
  }

  private static String describe(final Throwable exception) {
    final StringBuilder detail = new StringBuilder(String.valueOf(exception.getMessage()));
    Throwable cause = exception.getCause();
    while (cause != null && cause.getCause() != null && cause.getCause() != cause) {
      cause = cause.getCause();
    }
    if (cause != null && cause.getMessage() != null) {
      detail.append(" (").append(cause.getMessage()).append(")");
    }
    return abbreviate(detail.toString());
  }

  private static String abbreviate(final String text) {
    final String singleLine = text == null ? "" : text.replace('\n', ' ').replace('\r', ' ');
    return singleLine.length() <= MAX_DETAIL_LENGTH
        ? singleLine
        : singleLine.substring(0, MAX_DETAIL_LENGTH) + "...";
  }
}
