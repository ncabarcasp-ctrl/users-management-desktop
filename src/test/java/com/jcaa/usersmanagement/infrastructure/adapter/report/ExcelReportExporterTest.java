package com.jcaa.usersmanagement.infrastructure.adapter.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

class ExcelReportExporterTest {

  private final ExcelReportExporter exporter = new ExcelReportExporter();

  private static String read(final ZipFile zip, final String name) throws IOException {
    final ZipEntry entry = zip.getEntry(name);
    assertTrue(entry != null, "missing part " + name);
    return new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8);
  }

  @Test
  void identifiesItselfAsTheExcelStrategy() {
    assertEquals(ReportFormat.EXCEL, exporter.format());
  }

  @Test
  void writesAWorkbookWithAllTheRequiredParts() throws IOException {
    final Path file = Files.createTempDirectory("xlsx-test").resolve("out.xlsx");
    exporter.export(
        new QueryResult("Radios", List.of("radio"), List.of(List.of("Tropicana"))), file);

    try (ZipFile zip = new ZipFile(file.toFile())) {
      final Set<String> names = new HashSet<>();
      zip.stream().forEach(entry -> names.add(entry.getName()));
      assertEquals(
          Set.of(
              "[Content_Types].xml",
              "_rels/.rels",
              "xl/workbook.xml",
              "xl/_rels/workbook.xml.rels",
              "xl/styles.xml",
              "xl/worksheets/sheet1.xml"),
          names);
      assertTrue(read(zip, "xl/workbook.xml").contains("name=\"Radios\""));
    }
  }

  @Test
  void writesHeadersTextAndNumbersInTheirOwnCellTypes() throws IOException {
    final Path file = Files.createTempDirectory("xlsx-test").resolve("out.xlsx");
    exporter.export(
        new QueryResult(
            "Radios",
            List.of("radio", "frecuencia", "activa"),
            List.of(List.of("Tropicana", new BigDecimal("98.500"), true))),
        file);

    try (ZipFile zip = new ZipFile(file.toFile())) {
      final String sheet = read(zip, "xl/worksheets/sheet1.xml");
      assertTrue(sheet.contains("<c r=\"A1\" s=\"1\" t=\"inlineStr\"><is><t xml:space=\"preserve\">radio</t></is></c>"));
      assertTrue(sheet.contains("<c r=\"A2\" t=\"inlineStr\"><is><t xml:space=\"preserve\">Tropicana</t></is></c>"));
      assertTrue(sheet.contains("<c r=\"B2\"><v>98.500</v></c>"));
      assertTrue(sheet.contains("<c r=\"C2\" t=\"b\"><v>1</v></c>"));
    }
  }

  @Test
  void skipsNullCellsAndEscapesXml() throws IOException {
    final Path file = Files.createTempDirectory("xlsx-test").resolve("out.xlsx");
    exporter.export(
        new QueryResult(
            "Q", List.of("a", "b"), List.of(Arrays.asList("<R&D>", null))),
        file);

    try (ZipFile zip = new ZipFile(file.toFile())) {
      final String sheet = read(zip, "xl/worksheets/sheet1.xml");
      assertTrue(sheet.contains("&lt;R&amp;D&gt;"));
      assertFalse(sheet.contains("r=\"B2\""));
    }
  }

  @Test
  void buildsColumnLettersBeyondZ() {
    assertEquals("A", ExcelReportExporter.columnLetter(0));
    assertEquals("Z", ExcelReportExporter.columnLetter(25));
    assertEquals("AA", ExcelReportExporter.columnLetter(26));
    assertEquals("AB", ExcelReportExporter.columnLetter(27));
  }

  @Test
  void cleansTheSheetName() {
    assertEquals("Resultado", ExcelReportExporter.sheetName("[:*?/\\]"));
    assertEquals(31, ExcelReportExporter.sheetName("x".repeat(80)).length());
    assertEquals("Porcentaje de rechazo", ExcelReportExporter.sheetName("Porcentaje de rechazo"));
  }

  @Test
  void removesCharactersThatXmlDoesNotAllow() {
    assertEquals("ab", ExcelReportExporter.escape("a\u0001b"));
    assertEquals("a&quot;b&apos;", ExcelReportExporter.escape("a\"b'"));
  }

  @Test
  void wrapsInputOutputFailuresInAReportExportException() {
    final Path missing = Path.of("directory-that-does-not-exist-xyz", "out.xlsx");
    final QueryResult result = new QueryResult("Q", List.of("a"), List.of());

    assertThrows(ReportExportException.class, () -> exporter.export(result, missing));
  }
}
