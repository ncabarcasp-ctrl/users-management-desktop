package com.jcaa.usersmanagement.infrastructure.adapter.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class JsonReportExporterTest {

  private final JsonReportExporter exporter = new JsonReportExporter();

  @Test
  void identifiesItselfAsTheJsonStrategy() {
    assertEquals(ReportFormat.JSON, exporter.format());
  }

  @Test
  void writesQueryNameCountColumnsAndRecords() {
    final QueryResult result =
        new QueryResult(
            "Radios",
            List.of("radio", "frecuencia"),
            List.of(List.of("Tropicana", new BigDecimal("98.500")), List.of("Caracol", 1010L)));

    final String json = JsonReportExporter.toJson(result);

    assertTrue(json.contains("\"query\": \"Radios\""));
    assertTrue(json.contains("\"recordCount\": 2"));
    assertTrue(json.contains("\"columns\": [\"radio\", \"frecuencia\"]"));
    assertTrue(json.contains("{\"radio\": \"Tropicana\", \"frecuencia\": 98.500}"));
    assertTrue(json.contains("{\"radio\": \"Caracol\", \"frecuencia\": 1010}"));
  }

  @Test
  void writesNullsBooleansAndNonFiniteNumbers() {
    final QueryResult result =
        new QueryResult(
            "Mixed",
            List.of("a", "b", "c"),
            List.of(Arrays.asList(null, true, Double.NaN)));

    assertTrue(JsonReportExporter.toJson(result).contains("{\"a\": null, \"b\": true, \"c\": null}"));
  }

  @Test
  void escapesQuotesBackslashesAndControlCharacters() {
    assertEquals("\"a\\\"b\"", JsonReportExporter.quote("a\"b"));
    assertEquals("\"a\\\\b\"", JsonReportExporter.quote("a\\b"));
    assertEquals("\"a\\nb\"", JsonReportExporter.quote("a\nb"));
    assertEquals("\"\\u0001\"", JsonReportExporter.quote("\u0001"));
  }

  @Test
  void keepsAccentedCharactersAsTheyAre() {
    assertEquals("\"Compañía Ñandú\"", JsonReportExporter.quote("Compañía Ñandú"));
  }

  @Test
  void writesAnEmptyRecordListWhenThereAreNoRows() {
    final QueryResult result = new QueryResult("Vacio", List.of("a"), List.of());

    final String json = JsonReportExporter.toJson(result);

    assertTrue(json.contains("\"recordCount\": 0"));
    assertTrue(json.contains("\"records\": []"));
  }

  @Test
  void writesTheFileInUtf8() throws IOException {
    final Path file = Files.createTempDirectory("json-test").resolve("out.json");
    final QueryResult result =
        new QueryResult("Género", List.of("género"), List.of(List.of("Período")));

    exporter.export(result, file);

    final String content = Files.readString(file, StandardCharsets.UTF_8);
    assertTrue(content.contains("\"Género\""));
    assertTrue(content.contains("Período"));
  }

  @Test
  void wrapsInputOutputFailuresInAReportExportException() {
    final Path missing = Path.of("directory-that-does-not-exist-xyz", "out.json");
    final QueryResult result = new QueryResult("Q", List.of("a"), List.of());

    assertThrows(ReportExportException.class, () -> exporter.export(result, missing));
  }
}
