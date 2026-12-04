package com.jcaa.usersmanagement.domain.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public record QueryResult(String title, List<String> columns, List<List<Object>> rows) {

  public QueryResult {
    Objects.requireNonNull(title, "title is required");
    Objects.requireNonNull(columns, "columns are required");
    Objects.requireNonNull(rows, "rows are required");
    if (columns.isEmpty()) {
      throw new IllegalArgumentException("A result needs at least one column.");
    }
    columns = List.copyOf(columns);
    final List<List<Object>> copy = new ArrayList<>();
    for (final List<Object> row : rows) {
      if (row.size() != columns.size()) {
        throw new IllegalArgumentException("Every row must have one value per column.");
      }
      copy.add(Collections.unmodifiableList(new ArrayList<>(row)));
    }
    rows = Collections.unmodifiableList(copy);
  }

  public int rowCount() {
    return rows.size();
  }
}
