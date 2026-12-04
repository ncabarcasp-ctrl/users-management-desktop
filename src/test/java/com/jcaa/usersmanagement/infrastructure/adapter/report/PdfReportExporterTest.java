package com.jcaa.usersmanagement.infrastructure.adapter.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PdfReportExporterTest {

  private final PdfReportExporter exporter = new PdfReportExporter();

  private static String asText(final byte[] pdf) {
    return new String(pdf, StandardCharsets.ISO_8859_1);
  }

  private static QueryResult rows(final int count) {
    final List<List<Object>> rows = new ArrayList<>();
    for (int index = 0; index < count; index++) {
      rows.add(List.of("Programa " + index, (long) index));
    }
    return new QueryResult("Programas", List.of("programa", "emisiones"), rows);
  }

  @Test
  void identifiesItselfAsThePdfStrategy() {
    assertEquals(ReportFormat.PDF, exporter.format());
  }

  @Test
  void producesAWellFormedDocument() {
    final String pdf = asText(PdfReportExporter.build(rows(3)));

    assertTrue(pdf.startsWith("%PDF-1.4"));
    assertTrue(pdf.endsWith("%%EOF\n"));
    assertTrue(pdf.contains("/Type /Catalog"));
    assertTrue(pdf.contains("/Count 1"));
    assertTrue(pdf.contains("(Programas) Tj"));
    assertTrue(pdf.contains("(Programa 2) Tj"));
    assertTrue(pdf.contains("(Registros: 3) Tj"));
  }

  @Test
  void startxrefPointsToTheCrossReferenceTable() {
    final byte[] bytes = PdfReportExporter.build(rows(3));
    final String pdf = asText(bytes);

    final int marker = pdf.lastIndexOf("startxref\n") + "startxref\n".length();
    final int offset = Integer.parseInt(pdf.substring(marker, pdf.indexOf('\n', marker)).trim());

    assertEquals("xref", pdf.substring(offset, offset + 4));
  }

  @Test
  void everyObjectOffsetPointsToItsObjectHeader() {
    final byte[] bytes = PdfReportExporter.build(rows(80));
    final String pdf = asText(bytes);
    final int tableStart = pdf.lastIndexOf("xref\n0 ");
    final String[] lines = pdf.substring(tableStart).split("\n");
    final int objects = Integer.parseInt(lines[1].split(" ")[1]);

    for (int number = 1; number < objects; number++) {
      final int offset = Integer.parseInt(lines[2 + number].substring(0, 10));
      assertTrue(pdf.startsWith(number + " 0 obj", offset), "object " + number);
    }
  }

  @Test
  void splitsLongResultsAcrossPages() {
    final String pdf = asText(PdfReportExporter.build(rows(80)));

    assertTrue(pdf.contains("/Count 3"));
    assertTrue(pdf.contains("(Página 1 de 3) Tj"));
    assertTrue(pdf.contains("(Página 3 de 3) Tj"));
  }

  @Test
  void repeatsTheHeaderOnEveryPage() {
    final String pdf = asText(PdfReportExporter.build(rows(80)));

    int headers = 0;
    int from = 0;
    while ((from = pdf.indexOf("(programa) Tj", from)) >= 0) {
      headers++;
      from++;
    }
    assertEquals(3, headers);
  }

  @Test
  void showsAMessageWhenThereAreNoRows() {
    final String pdf = asText(PdfReportExporter.build(rows(0)));

    assertTrue(pdf.contains("(Sin resultados) Tj"));
    assertTrue(pdf.contains("/Count 1"));
  }

  @Test
  void escapesParenthesesAndBackslashes() {
    final QueryResult result =
        new QueryResult("Q", List.of("a"), List.of(List.of("uno (dos) \\ tres")));

    assertTrue(asText(PdfReportExporter.build(result)).contains("(uno \\(dos\\) \\\\ tres) Tj"));
  }

  @Test
  void truncatesTextThatDoesNotFitTheColumn() {
    final QueryResult result =
        new QueryResult(
            "Q", List.of("a", "b"), List.of(List.of("x".repeat(400), "y".repeat(400))));

    final String pdf = asText(PdfReportExporter.build(result));

    assertTrue(pdf.contains("..."));
    assertTrue(!pdf.contains("x".repeat(400)));
  }

  @Test
  void encodesAccentsInWinAnsi() {
    final QueryResult result =
        new QueryResult("Género", List.of("compañía"), List.of(List.of("Período")));

    final String pdf = asText(PdfReportExporter.build(result));

    assertTrue(pdf.contains("(G\u00e9nero) Tj"));
    assertTrue(pdf.contains("(compa\u00f1\u00eda) Tj"));
  }

  @Test
  void writesTheFile() throws IOException {
    final Path file = Files.createTempDirectory("pdf-test").resolve("out.pdf");

    exporter.export(rows(2), file);

    assertTrue(Files.size(file) > 300);
    assertTrue(asText(Files.readAllBytes(file)).startsWith("%PDF-1.4"));
  }

  @Test
  void wrapsInputOutputFailuresInAReportExportException() {
    final Path missing = Path.of("directory-that-does-not-exist-xyz", "out.pdf");

    assertThrows(ReportExportException.class, () -> exporter.export(rows(1), missing));
  }
}
