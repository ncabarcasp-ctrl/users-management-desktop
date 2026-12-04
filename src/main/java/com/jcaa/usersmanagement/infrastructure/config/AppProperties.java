package com.jcaa.usersmanagement.infrastructure.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.function.Function;

public final class AppProperties {

  private static final String PROPERTIES_FILE = "application.properties";

  private final Properties properties;
  private final Function<String, String> environment;

  public AppProperties() {
    this(AppProperties.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE));
  }

  // Package-private — test entry point: inject null to simulate file-not-found,
  // a failing stream to simulate IOException, or a valid stream for the happy path.
  AppProperties(final InputStream stream) {
    this(stream, key -> null);
  }

  AppProperties(final InputStream stream, final Function<String, String> environment) {
    this.properties = doLoad(stream);
    this.environment = environment;
  }

  public static AppProperties withEnvironmentOverrides() {
    return new AppProperties(
        AppProperties.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE), System::getenv);
  }

  private static Properties doLoad(final InputStream stream) {
    Objects.requireNonNull(stream, "File not found in classpath: " + PROPERTIES_FILE);
    final Properties props = new Properties();
    try (stream) {
      props.load(stream);
    } catch (final IOException exception) {
      throw ConfigurationException.becauseLoadFailed(exception);
    }
    return props;
  }

  public String get(final String key) {
    final String fromEnvironment = environment.apply(toEnvironmentName(key));
    if (Objects.nonNull(fromEnvironment) && !fromEnvironment.isBlank()) {
      return fromEnvironment;
    }
    final String value = properties.getProperty(key);
    Objects.requireNonNull(value, "Property not found in " + PROPERTIES_FILE + ": " + key);
    return value;
  }

  public String getOrDefault(final String key, final String defaultValue) {
    final String fromEnvironment = environment.apply(toEnvironmentName(key));
    if (Objects.nonNull(fromEnvironment) && !fromEnvironment.isBlank()) {
      return fromEnvironment;
    }
    final String value = properties.getProperty(key);
    return Objects.isNull(value) || value.isBlank() ? defaultValue : value;
  }

  static String toEnvironmentName(final String key) {
    return key.toUpperCase(Locale.ROOT).replace('.', '_');
  }

  public int getInt(final String key) {
    return Integer.parseInt(get(key));
  }
}
