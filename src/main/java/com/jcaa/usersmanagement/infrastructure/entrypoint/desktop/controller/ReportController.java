package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller;

import com.jcaa.usersmanagement.application.port.in.ExecuteReportQueryUseCase;
import com.jcaa.usersmanagement.application.port.in.ExportReportUseCase;
import com.jcaa.usersmanagement.application.port.in.NotifyReportUseCase;
import com.jcaa.usersmanagement.application.service.dto.command.ExecuteReportQueryCommand;
import com.jcaa.usersmanagement.application.service.dto.command.ExportReportCommand;
import com.jcaa.usersmanagement.application.service.dto.command.NotifyReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.ExportedReport;
import com.jcaa.usersmanagement.application.service.dto.result.NotificationStatus;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.util.List;
import java.util.Map;

public final class ReportController {

  private final ExecuteReportQueryUseCase executeReportQueryUseCase;
  private final ExportReportUseCase exportReportUseCase;
  private final NotifyReportUseCase notifyReportUseCase;

  public ReportController(
      final ExecuteReportQueryUseCase executeReportQueryUseCase,
      final ExportReportUseCase exportReportUseCase,
      final NotifyReportUseCase notifyReportUseCase) {
    this.executeReportQueryUseCase = executeReportQueryUseCase;
    this.exportReportUseCase = exportReportUseCase;
    this.notifyReportUseCase = notifyReportUseCase;
  }

  public List<ReportQuery> availableQueries() {
    return List.of(ReportQuery.values());
  }

  public QueryResult runQuery(final ReportQuery query, final Map<String, String> parameters) {
    return executeReportQueryUseCase.execute(new ExecuteReportQueryCommand(query, parameters));
  }

  public ExportedReport exportResult(final QueryResult result, final ReportFormat format) {
    return exportReportUseCase.execute(new ExportReportCommand(result, format));
  }

  public NotificationStatus notifyReport(
      final String queryName, final ReportFormat format, final int recordCount) {
    return notifyReportUseCase.execute(new NotifyReportCommand(queryName, format, recordCount));
  }
}
