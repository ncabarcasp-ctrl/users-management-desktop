package com.jcaa.usersmanagement.domain.enums;

public enum ReportFormat {
  JSON("json", "JSON"),
  EXCEL("xlsx", "Excel (.xlsx)"),
  PDF("pdf", "PDF");

  private final String extension;
  private final String label;

  ReportFormat(final String extension, final String label) {
    this.extension = extension;
    this.label = label;
  }

  public String extension() {
    return extension;
  }

  public String label() {
    return label;
  }
}
