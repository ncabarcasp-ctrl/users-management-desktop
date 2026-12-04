package com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.cli.io;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;
import org.junit.jupiter.api.Test;

class QueryResultPrinterTest {

  private static String print(final QueryResult result) {
    final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    final ConsoleIO console =
        new ConsoleIO(new Scanner(""), new PrintStream(bytes, true, StandardCharsets.UTF_8));
    new QueryResultPrinter(console).print(result);
    return bytes.toString(StandardCharsets.UTF_8);
  }

  @Test
  void printsTitleCountHeaderAndRows() {
    final String output =
        print(
            new QueryResult(
                "Radios",
                List.of("radio", "frecuencia"),
                List.of(List.of("Tropicana", new BigDecimal("98.500")))));

    assertTrue(output.contains("Radios  (1 records)"));
    assertTrue(output.contains("| radio"));
    assertTrue(output.contains("| Tropicana"));
    assertTrue(output.contains("98.500"));
  }

  @Test
  void printsNullsAsEmptyCells() {
    final String output = print(new QueryResult("Q", List.of("a", "b"), List.of(Arrays.asList("x", null))));

    assertTrue(output.contains("| x"));
  }

  @Test
  void truncatesVeryLongValues() {
    final String output = print(new QueryResult("Q", List.of("a"), List.of(List.of("z".repeat(100)))));

    assertTrue(output.contains("..."));
    assertTrue(!output.contains("z".repeat(40)));
  }

  @Test
  void printsOnlyTheHeaderWhenThereAreNoRows() {
    final String output = print(new QueryResult("Q", List.of("a"), List.of()));

    assertTrue(output.contains("Q  (0 records)"));
  }
}
