package com.jcaa.usersmanagement.application.service.dto.result;

public record NotificationStatus(boolean sent, String recipient, String detail) {

  public static NotificationStatus sent(final String recipient) {
    return new NotificationStatus(true, recipient, "Notification sent.");
  }

  public static NotificationStatus failed(final String recipient, final String detail) {
    return new NotificationStatus(false, recipient, detail);
  }
}
