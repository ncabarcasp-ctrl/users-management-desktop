package com.jcaa.usersmanagement.application.port.out;

import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.nio.file.Path;

public interface ReportExporterPort {
  ReportFormat format();

  void export(QueryResult result, Path target);
}
