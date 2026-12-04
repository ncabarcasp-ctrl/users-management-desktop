package com.jcaa.usersmanagement.domain.exception;

public final class InvalidReportParameterException extends DomainException {

  private static final String MESSAGE_BLANK = "The parameter '%s' is required.";
  private static final String MESSAGE_NOT_ALLOWED = "The value '%s' is not valid for '%s'. Allowed: %s.";

  private InvalidReportParameterException(final String message) {
    super(message);
  }

  public static InvalidReportParameterException becauseValueIsBlank(final String label) {
    return new InvalidReportParameterException(String.format(MESSAGE_BLANK, label));
  }

  public static InvalidReportParameterException becauseValueIsNotAllowed(
      final String label, final String value, final String allowed) {
    return new InvalidReportParameterException(
        String.format(MESSAGE_NOT_ALLOWED, value, label, allowed));
  }
}
