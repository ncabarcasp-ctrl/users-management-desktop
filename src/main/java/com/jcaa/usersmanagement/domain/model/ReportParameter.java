package com.jcaa.usersmanagement.domain.model;

import com.jcaa.usersmanagement.domain.exception.InvalidReportParameterException;
import java.util.List;
import java.util.Objects;

public record ReportParameter(String name, String label, List<String> allowedValues) {

  public ReportParameter {
    Objects.requireNonNull(name, "name is required");
    Objects.requireNonNull(label, "label is required");
    allowedValues = List.copyOf(Objects.requireNonNull(allowedValues, "allowedValues is required"));
  }

  public static ReportParameter text(final String name, final String label) {
    return new ReportParameter(name, label, List.of());
  }

  public static ReportParameter choice(
      final String name, final String label, final String... allowedValues) {
    return new ReportParameter(name, label, List.of(allowedValues));
  }

  public boolean isChoice() {
    return !allowedValues.isEmpty();
  }

  public String normalize(final String rawValue) {
    if (Objects.isNull(rawValue) || rawValue.isBlank()) {
      throw InvalidReportParameterException.becauseValueIsBlank(label);
    }
    final String value = rawValue.trim();
    if (!isChoice()) {
      return value;
    }
    return allowedValues.stream()
        .filter(allowed -> allowed.equalsIgnoreCase(value))
        .findFirst()
        .orElseThrow(
            () ->
                InvalidReportParameterException.becauseValueIsNotAllowed(
                    label, value, String.join(", ", allowedValues)));
  }
}
