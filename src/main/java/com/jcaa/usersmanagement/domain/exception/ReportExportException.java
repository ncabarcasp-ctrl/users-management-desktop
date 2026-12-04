package com.jcaa.usersmanagement.domain.exception;

public final class ReportExportException extends DomainException {

  private static final String MESSAGE_FAILED = "Could not export the report as %s: %s";
  private static final String MESSAGE_UNSUPPORTED = "There is no exporter for the format %s.";

  private ReportExportException(final String message, final Throwable cause) {
    super(message, cause);
  }

  public static ReportExportException becauseWriteFailed(
      final String format, final Throwable cause) {
    return new ReportExportException(
        String.format(MESSAGE_FAILED, format, cause.getMessage()), cause);
  }

  public static ReportExportException becauseFormatIsUnsupported(final String format) {
    return new ReportExportException(String.format(MESSAGE_UNSUPPORTED, format), null);
  }
}
