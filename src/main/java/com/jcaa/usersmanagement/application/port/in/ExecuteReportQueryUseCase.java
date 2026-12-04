package com.jcaa.usersmanagement.application.port.in;

import com.jcaa.usersmanagement.application.service.dto.command.ExecuteReportQueryCommand;
import com.jcaa.usersmanagement.domain.model.QueryResult;

public interface ExecuteReportQueryUseCase {
  QueryResult execute(ExecuteReportQueryCommand command);
}
