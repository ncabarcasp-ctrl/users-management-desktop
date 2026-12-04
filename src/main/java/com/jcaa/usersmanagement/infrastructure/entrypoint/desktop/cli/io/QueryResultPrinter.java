package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io;

import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.math.BigDecimal;
import java.util.List;

public final class QueryResultPrinter {

  private static final int MAX_COLUMN_WIDTH = 32;
  private static final String ELLIPSIS = "...";

  private final ConsoleIO console;

  public QueryResultPrinter(final ConsoleIO console) {
    this.console = console;
  }

  public void print(final QueryResult result) {
    final int[] widths = widths(result);
    console.println();
    console.println("  " + result.title() + "  (" + result.rowCount() + " records)");
    console.println("  " + line(widths));
    console.println("  " + format(result.columns(), widths));
    console.println("  " + line(widths));
    for (final List<Object> row : result.rows()) {
      console.println("  " + format(toText(row), widths));
    }
    console.println("  " + line(widths));
  }

  private static int[] widths(final QueryResult result) {
    final int[] widths = new int[result.columns().size()];
    for (int column = 0; column < widths.length; column++) {
      int width = result.columns().get(column).length();
      for (final List<Object> row : result.rows()) {
        width = Math.max(width, display(row.get(column)).length());
      }
      widths[column] = Math.min(width, MAX_COLUMN_WIDTH);
    }
    return widths;
  }

  private static List<String> toText(final List<Object> row) {
    return row.stream().map(QueryResultPrinter::display).toList();
  }

  private static String display(final Object value) {
    if (value == null) {
      return "";
    }
    return value instanceof BigDecimal decimal ? decimal.toPlainString() : value.toString();
  }

  private static String format(final List<String> cells, final int[] widths) {
    final StringBuilder line = new StringBuilder("| ");
    for (int column = 0; column < widths.length; column++) {
      line.append(pad(cells.get(column), widths[column])).append(" | ");
    }
    return line.toString().stripTrailing();
  }

  private static String pad(final String text, final int width) {
    final String fitted =
        text.length() <= width
            ? text
            : text.substring(0, Math.max(0, width - ELLIPSIS.length())) + ELLIPSIS;
    return String.format("%-" + width + "s", fitted);
  }

  private static String line(final int[] widths) {
    final StringBuilder line = new StringBuilder("+");
    for (final int width : widths) {
      line.append("-".repeat(width + 2)).append("+");
    }
    return line.toString();
  }
}
