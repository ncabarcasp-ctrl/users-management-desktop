package com.jcaa.usersmanagement.infrastructure.adapter.report;

import com.jcaa.usersmanagement.application.port.out.ReportExporterPort;
import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.exception.ReportExportException;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PdfReportExporter implements ReportExporterPort {

  private static final Charset WIN_ANSI = Charset.forName("windows-1252");
  private static final double PAGE_WIDTH = 842;
  private static final double PAGE_HEIGHT = 595;
  private static final double MARGIN = 36;
  private static final double TITLE_SIZE = 14;
  private static final double TEXT_SIZE = 8.5;
  private static final double HEADER_ROW = 18;
  private static final double ROW = 15;
  private static final double PADDING = 4;
  private static final double TABLE_TOP = PAGE_HEIGHT - MARGIN - 52;
  private static final double BOTTOM_LIMIT = MARGIN + 14;
  private static final String ELLIPSIS = "...";

  @Override
  public ReportFormat format() {
    return ReportFormat.PDF;
  }

  @Override
  public void export(final QueryResult result, final Path target) {
    try {
      Files.write(target, build(result));
    } catch (final IOException exception) {
      throw ReportExportException.becauseWriteFailed(format().label(), exception);
    }
  }

  static byte[] build(final QueryResult result) {
    final double[] widths = columnWidths(result);
    final int rowsPerPage = Math.max(1, (int) ((TABLE_TOP - BOTTOM_LIMIT - HEADER_ROW) / ROW));
    final int pageCount = Math.max(1, (int) Math.ceil(result.rowCount() / (double) rowsPerPage));

    final List<byte[]> objects = new ArrayList<>();
    objects.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
    final StringBuilder kids = new StringBuilder();
    for (int page = 0; page < pageCount; page++) {
      kids.append(5 + 2 * page).append(" 0 R ");
    }
    objects.add(ascii("<< /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + pageCount + " >>"));
    objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
    objects.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));

    for (int page = 0; page < pageCount; page++) {
      final byte[] content = pageContent(result, widths, rowsPerPage, page, pageCount);
      objects.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + number(PAGE_WIDTH) + " "
          + number(PAGE_HEIGHT) + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents "
          + (6 + 2 * page) + " 0 R >>"));
      objects.add(stream(content));
    }
    return assemble(objects);
  }

  private static byte[] pageContent(
      final QueryResult result,
      final double[] widths,
      final int rowsPerPage,
      final int page,
      final int pageCount) {
    final StringBuilder content = new StringBuilder();
    final double usable = PAGE_WIDTH - 2 * MARGIN;

    text(content, "F2", TITLE_SIZE, MARGIN, PAGE_HEIGHT - MARGIN - 14,
        fit(result.title(), usable, TITLE_SIZE, true));
    text(content, "F1", TEXT_SIZE, MARGIN, PAGE_HEIGHT - MARGIN - 30, "Registros: " + result.rowCount());

    double x = MARGIN;
    final double headerBottom = TABLE_TOP - HEADER_ROW;
    content.append("0.90 g ").append(number(MARGIN)).append(' ').append(number(headerBottom)).append(' ')
        .append(number(sum(widths))).append(' ').append(number(HEADER_ROW)).append(" re f 0 g\n");
    for (int column = 0; column < widths.length; column++) {
      text(content, "F2", TEXT_SIZE, x + PADDING, headerBottom + 5,
          fit(result.columns().get(column), widths[column] - 2 * PADDING, TEXT_SIZE, true));
      x += widths[column];
    }

    final int from = page * rowsPerPage;
    final int to = Math.min(result.rowCount(), from + rowsPerPage);
    double rowTop = headerBottom;
    if (result.rowCount() == 0) {
      text(content, "F1", TEXT_SIZE, MARGIN + PADDING, rowTop - 11, "Sin resultados");
    }
    for (int rowIndex = from; rowIndex < to; rowIndex++) {
      x = MARGIN;
      for (int column = 0; column < widths.length; column++) {
        final Object value = result.rows().get(rowIndex).get(column);
        text(content, "F1", TEXT_SIZE, x + PADDING, rowTop - 11,
            fit(display(value), widths[column] - 2 * PADDING, TEXT_SIZE, false));
        x += widths[column];
      }
      rowTop -= ROW;
      content.append("0.80 G 0.4 w ").append(number(MARGIN)).append(' ').append(number(rowTop))
          .append(" m ").append(number(MARGIN + sum(widths))).append(' ').append(number(rowTop))
          .append(" l S 0 G\n");
    }
    text(content, "F1", 8, MARGIN, MARGIN - 4, "Página " + (page + 1) + " de " + pageCount);
    return content.toString().getBytes(StandardCharsets.ISO_8859_1);
  }

  private static double[] columnWidths(final QueryResult result) {
    final double usable = PAGE_WIDTH - 2 * MARGIN;
    final double[] widths = new double[result.columns().size()];
    for (int column = 0; column < widths.length; column++) {
      double natural = width(result.columns().get(column), TEXT_SIZE, true);
      for (final List<Object> row : result.rows()) {
        natural = Math.max(natural, width(display(row.get(column)), TEXT_SIZE, false));
      }
      widths[column] = Math.min(natural + 2 * PADDING, usable * 0.45);
    }
    final double total = sum(widths);
    if (total > usable) {
      for (int column = 0; column < widths.length; column++) {
        widths[column] = widths[column] * usable / total;
      }
    }
    return widths;
  }

  private static double sum(final double[] values) {
    double total = 0;
    for (final double value : values) {
      total += value;
    }
    return total;
  }

  private static String display(final Object value) {
    if (value == null) {
      return "";
    }
    return value instanceof BigDecimal decimal ? decimal.toPlainString() : value.toString();
  }

  private static String fit(final String text, final double maxWidth, final double size, final boolean bold) {
    final String clean = text.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
    if (width(clean, size, bold) <= maxWidth) {
      return clean;
    }
    String shortened = clean;
    while (!shortened.isEmpty() && width(shortened + ELLIPSIS, size, bold) > maxWidth) {
      shortened = shortened.substring(0, shortened.length() - 1);
    }
    return shortened + ELLIPSIS;
  }

  private static void text(
      final StringBuilder content,
      final String font,
      final double size,
      final double x,
      final double y,
      final String value) {
    final byte[] encoded = value.getBytes(WIN_ANSI);
    final StringBuilder literal = new StringBuilder();
    for (final byte current : encoded) {
      final char character = (char) (current & 0xFF);
      if (character == '(' || character == ')' || character == '\\') {
        literal.append('\\');
      }
      literal.append(character);
    }
    content.append("BT /").append(font).append(' ').append(number(size)).append(" Tf ")
        .append(number(x)).append(' ').append(number(y)).append(" Td (")
        .append(literal).append(") Tj ET\n");
  }

  private static byte[] stream(final byte[] content) {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    out.writeBytes(ascii("<< /Length " + content.length + " >>\nstream\n"));
    out.writeBytes(content);
    out.writeBytes(ascii("\nendstream"));
    return out.toByteArray();
  }

  private static byte[] assemble(final List<byte[]> objects) {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    final List<Integer> offsets = new ArrayList<>();
    out.writeBytes(ascii("%PDF-1.4\n%\u00e2\u00e3\u00cf\u00d3\n"));
    for (int index = 0; index < objects.size(); index++) {
      offsets.add(out.size());
      out.writeBytes(ascii((index + 1) + " 0 obj\n"));
      out.writeBytes(objects.get(index));
      out.writeBytes(ascii("\nendobj\n"));
    }
    final int xref = out.size();
    final StringBuilder table = new StringBuilder("xref\n0 " + (objects.size() + 1) + "\n");
    table.append("0000000000 65535 f \n");
    for (final int offset : offsets) {
      table.append(String.format(Locale.ROOT, "%010d 00000 n \n", offset));
    }
    table.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\n")
        .append("startxref\n").append(xref).append("\n%%EOF\n");
    out.writeBytes(ascii(table.toString()));
    return out.toByteArray();
  }

  private static byte[] ascii(final String text) {
    return text.getBytes(StandardCharsets.ISO_8859_1);
  }

  private static String number(final double value) {
    return String.format(Locale.ROOT, "%.2f", value);
  }

  static double width(final String text, final double size, final boolean bold) {
    double units = 0;
    for (int index = 0; index < text.length(); index++) {
      units += charWidth(text.charAt(index));
    }
    return units / 1000.0 * size * (bold ? 1.07 : 1.0);
  }

  private static final int[] HELVETICA_WIDTHS = {
    278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333, 278, 278,
    556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556,
    1015, 667, 667, 722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778,
    667, 778, 722, 667, 611, 722, 667, 944, 667, 667, 611, 278, 278, 278, 469, 556,
    333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222, 833, 556, 556,
    556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584
  };

  private static int charWidth(final char character) {
    if (character >= ' ' && character <= '~') {
      return HELVETICA_WIDTHS[character - ' '];
    }
    return Character.isUpperCase(character) ? 667 : 556;
  }
}
