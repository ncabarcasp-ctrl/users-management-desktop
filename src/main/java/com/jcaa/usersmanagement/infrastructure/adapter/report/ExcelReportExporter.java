package com.jcaa.usersmanagement.infrastructure.adapter.report;

import com.jcaa.usersmanagement.application.port.out.ReportExporterPort;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class ExcelReportExporter implements ReportExporterPort {

  private static final String XML_HEADER = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n";
  private static final String MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
  private static final String REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships";
  private static final String OFFICE_REL = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
  private static final int MAX_SHEET_NAME = 31;
  private static final int MAX_COLUMN_WIDTH = 60;

  @Override
  public ReportFormat format() {
    return ReportFormat.EXCEL;
  }

  @Override
  public void export(final QueryResult result, final Path target) {
    try (OutputStream file = Files.newOutputStream(target);
        ZipOutputStream zip = new ZipOutputStream(file, StandardCharsets.UTF_8)) {
      write(zip, "[Content_Types].xml", contentTypes());
      write(zip, "_rels/.rels", rootRelationships());
      write(zip, "xl/workbook.xml", workbook(sheetName(result.title())));
      write(zip, "xl/_rels/workbook.xml.rels", workbookRelationships());
      write(zip, "xl/styles.xml", styles());
      write(zip, "xl/worksheets/sheet1.xml", sheet(result));
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(format().label(), exception);
    }
  }

  private static void write(final ZipOutputStream zip, final String name, final String content)
      throws IOException {
    zip.putNextEntry(new ZipEntry(name));
    zip.write(content.getBytes(StandardCharsets.UTF_8));
    zip.closeEntry();
  }

  private static String contentTypes() {
    return XML_HEADER
        + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
        + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
        + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
        + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
        + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
        + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
        + "</Types>";
  }

  private static String rootRelationships() {
    return XML_HEADER
        + "<Relationships xmlns=\"" + REL_NS + "\">"
        + "<Relationship Id=\"rId1\" Type=\"" + OFFICE_REL + "/officeDocument\" Target=\"xl/workbook.xml\"/>"
        + "</Relationships>";
  }

  private static String workbook(final String sheetName) {
    return XML_HEADER
        + "<workbook xmlns=\"" + MAIN_NS + "\" xmlns:r=\"" + OFFICE_REL + "\">"
        + "<sheets><sheet name=\"" + escape(sheetName) + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets>"
        + "</workbook>";
  }

  private static String workbookRelationships() {
    return XML_HEADER
        + "<Relationships xmlns=\"" + REL_NS + "\">"
        + "<Relationship Id=\"rId1\" Type=\"" + OFFICE_REL + "/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
        + "<Relationship Id=\"rId2\" Type=\"" + OFFICE_REL + "/styles\" Target=\"styles.xml\"/>"
        + "</Relationships>";
  }

  private static String styles() {
    return XML_HEADER
        + "<styleSheet xmlns=\"" + MAIN_NS + "\">"
        + "<fonts count=\"2\">"
        + "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
        + "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>"
        + "</fonts>"
        + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill>"
        + "<fill><patternFill patternType=\"gray125\"/></fill></fills>"
        + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
        + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
        + "<cellXfs count=\"2\">"
        + "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
        + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyFont=\"1\"/>"
        + "</cellXfs>"
        + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
        + "</styleSheet>";
  }

  private static String sheet(final QueryResult result) {
    final StringBuilder xml = new StringBuilder(XML_HEADER);
    xml.append("<worksheet xmlns=\"").append(MAIN_NS).append("\">");
    xml.append("<sheetViews><sheetView workbookViewId=\"0\">")
        .append("<pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/>")
        .append("</sheetView></sheetViews>");
    xml.append("<cols>");
    for (int index = 0; index < result.columns().size(); index++) {
      xml.append("<col min=\"").append(index + 1).append("\" max=\"").append(index + 1)
          .append("\" width=\"").append(columnWidth(result, index)).append("\" customWidth=\"1\"/>");
    }
    xml.append("</cols><sheetData>");
    appendHeader(xml, result.columns());
    for (int rowIndex = 0; rowIndex < result.rows().size(); rowIndex++) {
      appendRow(xml, rowIndex + 2, result.rows().get(rowIndex));
    }
    return xml.append("</sheetData></worksheet>").toString();
  }

  private static int columnWidth(final QueryResult result, final int columnIndex) {
    int width = result.columns().get(columnIndex).length();
    for (final List<Object> row : result.rows()) {
      final Object value = row.get(columnIndex);
      if (value != null) {
        width = Math.max(width, display(value).length());
      }
    }
    return Math.min(width + 3, MAX_COLUMN_WIDTH);
  }

  private static void appendHeader(final StringBuilder xml, final List<String> columns) {
    xml.append("<row r=\"1\">");
    for (int index = 0; index < columns.size(); index++) {
      xml.append("<c r=\"").append(columnLetter(index)).append("1\" s=\"1\" t=\"inlineStr\">")
          .append("<is><t xml:space=\"preserve\">").append(escape(columns.get(index)))
          .append("</t></is></c>");
    }
    xml.append("</row>");
  }

  private static void appendRow(final StringBuilder xml, final int rowNumber, final List<Object> row) {
    xml.append("<row r=\"").append(rowNumber).append("\">");
    for (int index = 0; index < row.size(); index++) {
      final Object value = row.get(index);
      if (value == null) {
        continue;
      }
      final String reference = columnLetter(index) + rowNumber;
      if (value instanceof Boolean flag) {
        xml.append("<c r=\"").append(reference).append("\" t=\"b\"><v>")
            .append(flag ? 1 : 0).append("</v></c>");
      } else if (isFiniteNumber(value)) {
        xml.append("<c r=\"").append(reference).append("\"><v>").append(display(value)).append("</v></c>");
      } else {
        xml.append("<c r=\"").append(reference).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
            .append(escape(display(value))).append("</t></is></c>");
      }
    }
    xml.append("</row>");
  }

  private static boolean isFiniteNumber(final Object value) {
    if (!(value instanceof Number number)) {
      return false;
    }
    return !(value instanceof Double || value instanceof Float) || Double.isFinite(number.doubleValue());
  }

  private static String display(final Object value) {
    return value instanceof BigDecimal decimal ? decimal.toPlainString() : value.toString();
  }

  static String columnLetter(final int zeroBasedIndex) {
    final StringBuilder letters = new StringBuilder();
    int index = zeroBasedIndex;
    do {
      letters.insert(0, (char) ('A' + index % 26));
      index = index / 26 - 1;
    } while (index >= 0);
    return letters.toString();
  }

  static String sheetName(final String title) {
    String name = title.replaceAll("[\\[\\]:*?/\\\\]", " ").trim();
    if (name.length() > MAX_SHEET_NAME) {
      name = name.substring(0, MAX_SHEET_NAME).trim();
    }
    return name.isEmpty() ? "Resultado" : name;
  }

  static String escape(final String text) {
    final StringBuilder escaped = new StringBuilder();
    for (int index = 0; index < text.length(); index++) {
      final char character = text.charAt(index);
      switch (character) {
        case '&' -> escaped.append("&amp;");
        case '<' -> escaped.append("&lt;");
        case '>' -> escaped.append("&gt;");
        case '"' -> escaped.append("&quot;");
        case '\'' -> escaped.append("&apos;");
        default -> {
          final boolean allowed = character == '\t' || character == '\n' || character == '\r' || character >= 0x20;
          if (allowed) {
            escaped.append(character);
          }
        }
      }
    }
    return escaped.toString();
  }
}
