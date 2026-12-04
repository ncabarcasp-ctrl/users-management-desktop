package com.jcaa.usersmanagement.application.service.dto.command;

import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import java.util.Map;
import java.util.Objects;

public record ExecuteReportQueryCommand(ReportQuery query, Map<String, String> parameters) {

  public ExecuteReportQueryCommand {
    Objects.requireNonNull(query, "query is required");
    parameters = Map.copyOf(Objects.requireNonNull(parameters, "parameters are required"));
  }
}
