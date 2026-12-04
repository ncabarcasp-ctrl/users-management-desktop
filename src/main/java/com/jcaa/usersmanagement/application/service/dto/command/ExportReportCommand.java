package com.jcaa.usersmanagement.application.service.dto.command;

import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.util.Objects;

public record ExportReportCommand(QueryResult result, ReportFormat format) {

  public ExportReportCommand {
    Objects.requireNonNull(result, "result is required");
    Objects.requireNonNull(format, "format is required");
  }
}
