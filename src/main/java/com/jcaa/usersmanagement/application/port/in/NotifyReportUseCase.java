package com.jcaa.usersmanagement.application.port.in;

import com.jcaa.usersmanagement.application.service.dto.command.NotifyReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.NotificationStatus;

public interface NotifyReportUseCase {
  NotificationStatus execute(NotifyReportCommand command);
}
