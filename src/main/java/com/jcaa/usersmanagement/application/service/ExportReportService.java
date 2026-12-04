package com.jcaa.usersmanagement.application.service;

import com.jcaa.usersmanagement.application.port.in.ExportReportUseCase;
import com.jcaa.usersmanagement.application.port.out.ReportExporterPort;
import com.jcaa.usersmanagement.application.service.dto.command.ExportReportCommand;
import com.jcaa.usersmanagement.application.service.dto.result.ExportedReport;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ExportReportService implements ExportReportUseCase {

  private static final DateTimeFormatter FILE_STAMP =
      DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
  private static final int MAX_NAME_LENGTH = 60;

  private final Map<ReportFormat, ReportExporterPort> strategies = new EnumMap<>(ReportFormat.class);
  private final Path outputDirectory;
  private final Clock clock;

  public ExportReportService(
      final List<ReportExporterPort> exporters, final Path outputDirectory, final Clock clock) {
    for (final ReportExporterPort exporter : exporters) {
      if (strategies.put(exporter.format(), exporter) != null) {
        throw new IllegalArgumentException("Duplicate exporter for " + exporter.format());
      }
    }
    this.outputDirectory = outputDirectory;
    this.clock = clock;
  }

  @Override
  public ExportedReport execute(final ExportReportCommand command) {
    final ReportExporterPort strategy = strategies.get(command.format());
    if (strategy == null) {
      throw ReportExportException.becauseFormatIsUnsupported(command.format().name());
    }
    final Path target = outputDirectory.resolve(buildFileName(command));
    try {
      Files.createDirectories(outputDirectory);
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(command.format().label(), exception);
    }
    strategy.export(command.result(), target);
    return new ExportedReport(target, command.format(), command.result().rowCount());
  }

  private String buildFileName(final ExportReportCommand command) {
    final String stamp = LocalDateTime.now(clock).format(FILE_STAMP);
    return slug(command.result().title()) + "_" + stamp + "." + command.format().extension();
  }

  static String slug(final String title) {
    final String plain =
        Normalizer.normalize(title, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    String slug = plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    slug = slug.replaceAll("^-+|-+$", "");
    if (slug.length() > MAX_NAME_LENGTH) {
      slug = slug.substring(0, MAX_NAME_LENGTH).replaceAll("-+$", "");
    }
    return slug.isEmpty() ? "report" : slug;
  }
}
