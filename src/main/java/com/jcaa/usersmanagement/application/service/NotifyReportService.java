package com.jcaa.usersmanagement.application.service;

import com.jcaa.usersmanagement.application.port.in.NotifyReportUseCase;
import com.jcaa.usersmanagement.application.port.out.EmailSenderPort;
import com.jcaa.usersmanagement.application.service.dto.command.NotifyReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.NotificationStatus;
import com.jcaa.usersmanagement.domain.model.EmailDestinationModel;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class NotifyReportService implements NotifyReportUseCase {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
  private static final String SUBJECT = "Reporte generado: %s";
  private static final String RECIPIENT_NAME = "Reports";
  private static final String MISSING_RECIPIENT =
      "No recipient configured (set report.notification.to or REPORT_NOTIFICATION_TO).";

  private final EmailSenderPort emailSenderPort;
  private final String recipient;
  private final Clock clock;

  public NotifyReportService(
      final EmailSenderPort emailSenderPort, final String recipient, final Clock clock) {
    this.emailSenderPort = emailSenderPort;
    this.recipient = recipient == null ? "" : recipient.trim();
    this.clock = clock;
  }

  @Override
  public NotificationStatus execute(final NotifyReportCommand command) {
    if (recipient.isEmpty()) {
      return NotificationStatus.failed("", MISSING_RECIPIENT);
    }
    try {
      emailSenderPort.send(
          new EmailDestinationModel(
              recipient,
              RECIPIENT_NAME,
              String.format(SUBJECT, command.queryName()),
              buildBody(command)));
      return NotificationStatus.sent(recipient);
    } catch (final RuntimeException exception) {
      return NotificationStatus.failed(recipient, exception.getMessage());
    }
  }

  private String buildBody(final NotifyReportCommand command) {
    return "<html><body>"
        + "<h3>Reporte generado</h3>"
        + "<ul>"
        + "<li><b>Consulta:</b> " + escape(command.queryName()) + "</li>"
        + "<li><b>Fecha:</b> " + LocalDateTime.now(clock).format(DATE_TIME) + "</li>"
        + "<li><b>Formato:</b> " + escape(command.format().label()) + "</li>"
        + "<li><b>Registros:</b> " + command.recordCount() + "</li>"
        + "</ul>"
        + "</body></html>";
  }

  private static String escape(final String text) {
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
