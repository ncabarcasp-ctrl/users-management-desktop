package com.jcaa.usersmanagement.application.service;

import com.jcaa.usersmanagement.application.port.in.ExecuteReportQueryUseCase;
import com.jcaa.usersmanagement.application.port.out.ReportQueryPort;
import com.jcaa.usersmanagement.application.service.dto.command.ExecuteReportQueryCommand;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import com.jcaa.usersmanagement.domain.model.ReportParameter;
import java.util.ArrayList;
import java.util.List;

public final class ExecuteReportQueryService implements ExecuteReportQueryUseCase {

  private final ReportQueryPort reportQueryPort;

  public ExecuteReportQueryService(final ReportQueryPort reportQueryPort) {
    this.reportQueryPort = reportQueryPort;
  }

  @Override
  public QueryResult execute(final ExecuteReportQueryCommand command) {
    final List<String> values = new ArrayList<>();
    for (final ReportParameter parameter : command.query().parameters()) {
      values.add(parameter.normalize(command.parameters().get(parameter.name())));
    }
    return reportQueryPort.execute(command.query(), values);
  }
}
