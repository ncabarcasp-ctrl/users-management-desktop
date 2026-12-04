package com.jcaa.usersmanagement.application.port.in;

import com.jcaa.usersmanagement.application.service.dto.command.ExportReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.ExportedReport;

public interface ExportReportUseCase {
  ExportedReport execute(ExportReportCommand command);
}
