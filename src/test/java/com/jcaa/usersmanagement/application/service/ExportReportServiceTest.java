package com.jcaa.usersmanagement.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.application.port.out.ReportExporterPort;
import com.jcaa.usersmanagement.application.service.dto.command.ExportReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.ExportedReport;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExportReportServiceTest {

  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-01T15:30:45Z"), ZoneOffset.UTC);

  private final List<String> calls = new ArrayList<>();
  private Path directory;
  private ExportReportService service;

  private ReportExporterPort exporter(final ReportFormat format) {
    return new ReportExporterPort() {
      @Override
      public ReportFormat format() {
        return format;
      }

      @Override
      public void export(final QueryResult result, final Path target) {
        calls.add(format + ":" + target.getFileName());
      }
    };
  }

  private QueryResult result(final String title) {
    return new QueryResult(title, List.of("c"), List.of(List.of("v"), List.of("w")));
  }

  @BeforeEach
  void setUp() throws IOException {
    directory = Files.createTempDirectory("reports-test").resolve("out");
    service =
        new ExportReportService(
            List.of(exporter(ReportFormat.JSON), exporter(ReportFormat.PDF)), directory, CLOCK);
  }

  @Test
  void usesTheStrategyOfTheRequestedFormat() {
    final ExportedReport exported =
        service.execute(new ExportReportCommand(result("Programas por radio"), ReportFormat.PDF));

    assertEquals(List.of("PDF:programas-por-radio_20261201_153045.pdf"), calls);
    assertEquals(ReportFormat.PDF, exported.format());
    assertEquals(2, exported.recordCount());
    assertEquals(directory.resolve("programas-por-radio_20261201_153045.pdf"), exported.file());
  }

  @Test
  void createsTheOutputDirectoryWhenItDoesNotExist() {
    service.execute(new ExportReportCommand(result("Reporte"), ReportFormat.JSON));

    assertTrue(Files.isDirectory(directory));
  }

  @Test
  void failsWhenThereIsNoExporterForTheFormat() {
    assertThrows(
        ReportExportException.class,
        () -> service.execute(new ExportReportCommand(result("Reporte"), ReportFormat.EXCEL)));
    assertTrue(calls.isEmpty());
  }

  @Test
  void rejectsTwoExportersForTheSameFormat() {
    assertThrows(
        IllegalArgumentException.class,
        () ->
            new ExportReportService(
                List.of(exporter(ReportFormat.JSON), exporter(ReportFormat.JSON)), directory, CLOCK));
  }

  @Test
  void buildsSafeFileNames() {
    assertEquals("conductores-en-programas-musicales",
        ExportReportService.slug("Conductores en programas musicales"));
    assertEquals("porcentaje-de-aprobacion-por-genero",
        ExportReportService.slug("Porcentaje de aprobación por género"));
    assertEquals("report", ExportReportService.slug("???"));
    assertTrue(ExportReportService.slug("a".repeat(200)).length() <= 60);
  }
}
