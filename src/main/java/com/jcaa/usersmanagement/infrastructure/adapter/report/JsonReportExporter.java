package com.jcaa.usersmanagement.infrastructure.adapter.report;

import com.jcaa.usersmanagement.application.port.out.ReportExporterPort;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class JsonReportExporter implements ReportExporterPort {

  @Override
  public ReportFormat format() {
    return ReportFormat.JSON;
  }

  @Override
  public void export(final QueryResult result, final Path target) {
    try {
      Files.writeString(target, toJson(result), StandardCharsets.UTF_8);
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(format().label(), exception);
    }
  }

  static String toJson(final QueryResult result) {
    final StringBuilder json = new StringBuilder();
    json.append("{\n");
    json.append("  \"query\": ").append(quote(result.title())).append(",\n");
    json.append("  \"recordCount\": ").append(result.rowCount()).append(",\n");
    json.append("  \"columns\": [");
    for (int index = 0; index < result.columns().size(); index++) {
      json.append(index == 0 ? "" : ", ").append(quote(result.columns().get(index)));
    }
    json.append("],\n");
    json.append("  \"records\": [");
    for (int rowIndex = 0; rowIndex < result.rows().size(); rowIndex++) {
      json.append(rowIndex == 0 ? "\n" : ",\n").append("    ");
      appendRecord(json, result.columns(), result.rows().get(rowIndex));
    }
    json.append(result.rows().isEmpty() ? "]\n" : "\n  ]\n");
    json.append("}\n");
    return json.toString();
  }

  private static void appendRecord(
      final StringBuilder json, final List<String> columns, final List<Object> row) {
    json.append("{");
    for (int index = 0; index < columns.size(); index++) {
      json.append(index == 0 ? "" : ", ")
          .append(quote(columns.get(index)))
          .append(": ")
          .append(value(row.get(index)));
    }
    json.append("}");
  }

  private static String value(final Object value) {
    if (value == null) {
      return "null";
    }
    if (value instanceof Boolean) {
      return value.toString();
    }
    if (value instanceof BigDecimal decimal) {
      return decimal.toPlainString();
    }
    if (value instanceof Double || value instanceof Float) {
      final double number = ((Number) value).doubleValue();
      return Double.isFinite(number) ? value.toString() : "null";
    }
    if (value instanceof Number) {
      return value.toString();
    }
    return quote(value.toString());
  }

  static String quote(final String text) {
    final StringBuilder quoted = new StringBuilder("\"");
    for (int index = 0; index < text.length(); index++) {
      final char character = text.charAt(index);
      switch (character) {
        case '"' -> quoted.append("\\\"");
        case '\\' -> quoted.append("\\\\");
        case '\n' -> quoted.append("\\n");
        case '\r' -> quoted.append("\\r");
        case '\t' -> quoted.append("\\t");
        case '\b' -> quoted.append("\\b");
        case '\f' -> quoted.append("\\f");
        default -> {
          if (character < 0x20 || character == '\u2028' || character == '\u2029') {
            quoted.append(String.format("\\u%04x", (int) character));
          } else {
            quoted.append(character);
          }
        }
      }
    }
    return quoted.append('"').toString();
  }
}
