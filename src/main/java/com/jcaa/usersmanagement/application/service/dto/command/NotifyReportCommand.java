package com.jcaa.usersmanagement.application.service.dto.command;

import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import java.util.Objects;

public record NotifyReportCommand(String queryName, ReportFormat format, int recordCount) {

  public NotifyReportCommand {
    Objects.requireNonNull(queryName, "queryName is required");
    Objects.requireNonNull(format, "format is required");
  }
}
