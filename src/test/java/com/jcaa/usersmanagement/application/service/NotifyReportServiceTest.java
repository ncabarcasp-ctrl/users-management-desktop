package com.jcaa.usersmanagement.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.application.port.out.EmailSenderPort;
import com.jcaa.usersmanagement.application.service.dto.command.NotifyReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.NotificationStatus;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.EmailSenderException;
import com.jcaa.usersmanagement.domain.model.EmailDestinationModel;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotifyReportServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-01T15:30:45Z"), ZoneOffset.UTC);

  private final List<EmailDestinationModel> sent = new ArrayList<>();

  private NotifyReportService service(final String recipient, final boolean failing) {
    final EmailSenderPort sender =
        destination -> {
          if (failing) {
            throw EmailSenderException.becauseSmtpFailed(
                destination.getDestinationEmail(), "connection refused");
          }
          sent.add(destination);
        };
    return new NotifyReportService(sender, recipient, CLOCK);
  }

  @Test
  void sendsTheQueryNameDateFormatAndRecordCount() {
    final NotificationStatus status =
        service("test@example.com", false)
            .execute(new NotifyReportCommand("Programas por radio", ReportFormat.EXCEL, 12));

    assertTrue(status.sent());
    assertEquals("test@example.com", status.recipient());
    assertEquals(1, sent.size());
    final EmailDestinationModel email = sent.get(0);
    assertEquals("test@example.com", email.getDestinationEmail());
    assertTrue(email.getSubject().contains("Programas por radio"));
    assertTrue(email.getBody().contains("Programas por radio"));
    assertTrue(email.getBody().contains("2026-12-01 15:30:45"));
    assertTrue(email.getBody().contains("Excel (.xlsx)"));
    assertTrue(email.getBody().contains("<b>Registros:</b> 12"));
  }

  @Test
  void reportsTheFailureWithoutThrowing() {
    final NotificationStatus status =
        service("test@example.com", true)
            .execute(new NotifyReportCommand("Reporte", ReportFormat.JSON, 3));

    assertFalse(status.sent());
    assertTrue(status.detail().contains("connection refused"));
    assertTrue(sent.isEmpty());
  }

  @Test
  void doesNotTrySendingWithoutARecipient() {
    final NotificationStatus status =
        service("  ", false).execute(new NotifyReportCommand("Reporte", ReportFormat.PDF, 1));

    assertFalse(status.sent());
    assertTrue(status.detail().contains("report.notification.to"));
    assertTrue(sent.isEmpty());
  }

  @Test
  void escapesHtmlInTheQueryName() {
    service("test@example.com", false)
        .execute(new NotifyReportCommand("<script>x</script>", ReportFormat.JSON, 1));

    assertFalse(sent.get(0).getBody().contains("<script>"));
    assertTrue(sent.get(0).getBody().contains("&lt;script&gt;"));
  }
}
