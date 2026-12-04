package com.jcaa.usersmanagement.infrastructure.adapter.persistence.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DatabaseConfigTest {

  @Test
  void keepsTheLocalUrlWhenNoSslModeIsConfigured() {
    final DatabaseConfig config = new DatabaseConfig("localhost", 3306, "crud_usuarios", "root", "x");

    assertEquals(
        "jdbc:mysql://localhost:3306/crud_usuarios?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
        config.buildJdbcUrl());
  }

  @Test
  void treatsABlankSslModeAsNotConfigured() {
    final DatabaseConfig config = new DatabaseConfig("localhost", 3306, "db", "root", "x", "  ");

    assertEquals(
        "jdbc:mysql://localhost:3306/db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true",
        config.buildJdbcUrl());
  }

  @Test
  void usesTheSslModeForRemoteServices() {
    final DatabaseConfig config =
        new DatabaseConfig("gateway01.example.tidbcloud.com", 4000, "cea", "abc.root", "x", "VERIFY_IDENTITY");

    assertEquals(
        "jdbc:mysql://gateway01.example.tidbcloud.com:4000/cea?sslMode=VERIFY_IDENTITY&serverTimezone=UTC&allowPublicKeyRetrieval=true",
        config.buildJdbcUrl());
  }
}
