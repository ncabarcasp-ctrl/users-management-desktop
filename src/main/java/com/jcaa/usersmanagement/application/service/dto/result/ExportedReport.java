package com.jcaa.usersmanagement.application.service.dto.result;

import com.jcaa.usersmanagement.domain.enums.ReportFormat;
import java.nio.file.Path;

public record ExportedReport(Path file, ReportFormat format, int recordCount) {}
