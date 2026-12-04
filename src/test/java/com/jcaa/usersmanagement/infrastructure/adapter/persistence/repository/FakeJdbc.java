package com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

final class FakeJdbc {

  final List<String> log = new ArrayList<>();
  private final List<String> columns;
  private final List<List<Object>> rows;
  private final String failingStep;
  private int cursor = -1;

  FakeJdbc(final List<String> columns, final List<List<Object>> rows, final String failingStep) {
    this.columns = columns;
    this.rows = rows;
    this.failingStep = failingStep;
  }

  Connection connection() {
    return proxy(
        Connection.class,
        (self, method, args) -> {
          switch (method.getName()) {
            case "prepareStatement":
              log.add("prepare:" + args[0]);
              if ("prepare".equals(failingStep)) {
                throw new SQLException("prepare failed");
              }
              return statement();
            case "close":
              log.add("close:connection");
              return null;
            default:
              return defaultValue(method);
          }
        });
  }

  private PreparedStatement statement() {
    return proxy(
        PreparedStatement.class,
        (self, method, args) -> {
          switch (method.getName()) {
            case "setString":
              log.add("set:" + args[0] + "=" + args[1]);
              return null;
            case "executeQuery":
              if ("executeQuery".equals(failingStep)) {
                throw new SQLException("Communications link failure");
              }
              return resultSet();
            case "close":
              log.add("close:statement");
              return null;
            default:
              return defaultValue(method);
          }
        });
  }

  private ResultSet resultSet() {
    return proxy(
        ResultSet.class,
        (self, method, args) -> {
          switch (method.getName()) {
            case "getMetaData":
              return metaData();
            case "next":
              cursor++;
              return cursor < rows.size();
            case "getObject":
              return rows.get(cursor).get((Integer) args[0] - 1);
            case "close":
              log.add("close:resultSet");
              return null;
            default:
              return defaultValue(method);
          }
        });
  }

  private ResultSetMetaData metaData() {
    return proxy(
        ResultSetMetaData.class,
        (self, method, args) -> {
          switch (method.getName()) {
            case "getColumnCount":
              return columns.size();
            case "getColumnLabel":
              return columns.get((Integer) args[0] - 1);
            default:
              return defaultValue(method);
          }
        });
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(final Class<T> type, final InvocationHandler handler) {
    return (T) Proxy.newProxyInstance(FakeJdbc.class.getClassLoader(), new Class<?>[] {type}, handler);
  }

  private static Object defaultValue(final Method method) {
    final Class<?> type = method.getReturnType();
    if (type == boolean.class) {
      return false;
    }
    if (type == int.class) {
      return 0;
    }
    if (type == long.class) {
      return 0L;
    }
    return null;
  }
}
