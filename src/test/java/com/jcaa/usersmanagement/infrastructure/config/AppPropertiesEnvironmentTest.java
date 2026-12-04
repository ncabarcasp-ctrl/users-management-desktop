package com.jcaa.usersmanagement.infrastructure.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AppPropertiesEnvironmentTest {

  private static AppProperties properties(final Map<String, String> environment) {
    final String file = "db.host=from-file\ndb.port=3306\nreport.output.dir=\n";
    return new AppProperties(
        new ByteArrayInputStream(file.getBytes(StandardCharsets.UTF_8)), environment::get);
  }

  @Test
  void anEnvironmentVariableOverridesTheFile() {
    assertEquals("remote.example.com", properties(Map.of("DB_HOST", "remote.example.com")).get("db.host"));
  }

  @Test
  void theFileIsUsedWhenThereIsNoVariable() {
    assertEquals("from-file", properties(Map.of()).get("db.host"));
  }

  @Test
  void aBlankVariableIsIgnored() {
    assertEquals("from-file", properties(Map.of("DB_HOST", "   ")).get("db.host"));
  }

  @Test
  void numericValuesCanComeFromTheEnvironment() {
    assertEquals(4000, properties(Map.of("DB_PORT", "4000")).getInt("db.port"));
  }

  @Test
  void getOrDefaultFallsBackOnlyWhenNothingIsConfigured() {
    final AppProperties properties = properties(Map.of("SMTP_HOST", "smtp-relay.brevo.com"));

    assertEquals("reports", properties.getOrDefault("report.output.dir", "reports"));
    assertEquals("none", properties.getOrDefault("missing.key", "none"));
    assertEquals("smtp-relay.brevo.com", properties.getOrDefault("smtp.host", "none"));
  }

  @Test
  void buildsEnvironmentNamesFromPropertyKeys() {
    assertEquals("DB_HOST", AppProperties.toEnvironmentName("db.host"));
    assertEquals("SMTP_FROM_ADDRESS", AppProperties.toEnvironmentName("smtp.from.address"));
    assertEquals("REPORT_NOTIFICATION_TO", AppProperties.toEnvironmentName("report.notification.to"));
  }
}
