package com.jcaa.usersmanagement.application.port.out;

import com.jcaa.usersmanagement.domain.enums.ReportQuery;
import com.jcaa.usersmanagement.domain.model.QueryResult;
import java.util.List;

public interface ReportQueryPort {
  QueryResult execute(ReportQuery query, List<String> parameterValues);
}
