package com.jcaa.usersmanagement.infrastructure.config;

import com.jcaa.usersmanagement.application.port.in.CreateRadioUseCase;
import com.jcaa.usersmanagement.application.port.in.CreateUserUseCase;
import com.jcaa.usersmanagement.application.port.in.DeleteRadioUseCase;
import com.jcaa.usersmanagement.application.port.in.DeleteUserUseCase;
import com.jcaa.usersmanagement.application.port.in.ExecuteReportQueryUseCase;
import com.jcaa.usersmanagement.application.port.in.ExportReportUseCase;
import com.jcaa.usersmanagement.application.port.in.GetAllRadiosUseCase;
import com.jcaa.usersmanagement.application.port.in.GetAllUsersUseCase;
import com.jcaa.usersmanagement.application.port.in.GetRadioByIdUseCase;
import com.jcaa.usersmanagement.application.port.in.GetUserByIdUseCase;
import com.jcaa.usersmanagement.application.port.in.LoginUseCase;
import com.jcaa.usersmanagement.application.port.in.NotifyReportUseCase;
import com.jcaa.usersmanagement.application.port.in.UpdateRadioUseCase;
import com.jcaa.usersmanagement.application.port.in.UpdateUserUseCase;
import com.jcaa.usersmanagement.application.port.out.ReportExporterPort;
import com.jcaa.usersmanagement.application.service.CreateRadioService;
import com.jcaa.usersmanagement.application.service.CreateUserService;
import com.jcaa.usersmanagement.application.service.DeleteRadioService;
import com.jcaa.usersmanagement.application.service.DeleteUserService;
import com.jcaa.usersmanagement.application.service.EmailNotificationService;
import com.jcaa.usersmanagement.application.service.ExecuteReportQueryService;
import com.jcaa.usersmanagement.application.service.ExportReportService;
import com.jcaa.usersmanagement.application.service.GetAllRadiosService;
import com.jcaa.usersmanagement.application.service.GetAllUsersService;
import com.jcaa.usersmanagement.application.service.GetRadioByIdService;
import com.jcaa.usersmanagement.application.service.GetUserByIdService;
import com.jcaa.usersmanagement.application.service.LoginService;
import com.jcaa.usersmanagement.application.service.NotifyReportService;
import com.jcaa.usersmanagement.application.service.UpdateRadioService;
import com.jcaa.usersmanagement.application.service.UpdateUserService;
import com.jcaa.usersmanagement.infrastructure.adapter.email.JavaMailEmailSenderAdapter;
import com.jcaa.usersmanagement.infrastructure.adapter.email.SmtpConfig;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.config.DatabaseConfig;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.config.DatabaseConnectionFactory;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository.RadioRepositoryMySQL;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository.ReportQueryRepositoryMySQL;
import com.jcaa.usersmanagement.infrastructure.adapter.persistence.repository.UserRepositoryMySQL;
import com.jcaa.usersmanagement.infrastructure.adapter.report.ExcelReportExporter;
import com.jcaa.usersmanagement.infrastructure.adapter.report.JsonReportExporter;
import com.jcaa.usersmanagement.infrastructure.adapter.report.PdfReportExporter;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.RadioController;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.ReportController;
import com.jcaa.usersmanagement.infrastructure.entrypoint.desktop.controller.UserController;

import jakarta.validation.Validator;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Clock;
import java.util.List;

public final class DependencyContainer {

  private static final String DB_HOST = "db.host";
  private static final String DB_PORT = "db.port";
  private static final String DB_NAME = "db.name";
  private static final String DB_USER = "db.username";
  private static final String DB_PASSWORD = "db.password";

  private static final String SMTP_HOST = "smtp.host";
  private static final String SMTP_PORT = "smtp.port";
  private static final String SMTP_USER = "smtp.username";
  private static final String SMTP_PASSWORD = "smtp.password";
  private static final String SMTP_FROM = "smtp.from.address";
  private static final String SMTP_FROM_NAME = "smtp.from.name";

  private static final String DB_SSL_MODE = "db.ssl.mode";
  private static final String REPORT_OUTPUT_DIR = "report.output.dir";
  private static final String REPORT_NOTIFICATION_TO = "report.notification.to";

  private final UserController userController;
  private final RadioController radioController;
  private final ReportController reportController;

  public DependencyContainer() {
    final AppProperties properties = AppProperties.withEnvironmentOverrides();

    // --- Base de datos y Adaptadores base ---
    final Connection connection = buildDatabaseConnection(properties);
    final UserRepositoryMySQL userRepository = new UserRepositoryMySQL(connection);
    final RadioRepositoryMySQL radioRepository = new RadioRepositoryMySQL(connection);

    final JavaMailEmailSenderAdapter emailSender =
        new JavaMailEmailSenderAdapter(buildSmtpConfig(properties));
    final EmailNotificationService emailNotification = new EmailNotificationService(emailSender);

    final Validator validator = ValidatorProvider.buildValidator();

    // --- Casos de uso de Usuario ---
    final CreateUserUseCase createUserUseCase =
        new CreateUserService(userRepository, userRepository, emailNotification, validator);
    final UpdateUserUseCase updateUserUseCase =
        new UpdateUserService(userRepository, userRepository, userRepository, emailNotification, validator);
    final DeleteUserUseCase deleteUserUseCase =
        new DeleteUserService(userRepository, userRepository, validator);
    final GetUserByIdUseCase getUserByIdUseCase = new GetUserByIdService(userRepository, validator);
    final GetAllUsersUseCase getAllUsersUseCase = new GetAllUsersService(userRepository);
    final LoginUseCase loginUseCase = new LoginService(userRepository, validator);

    this.userController =
        new UserController(
            createUserUseCase,
            updateUserUseCase,
            deleteUserUseCase,
            getUserByIdUseCase,
            getAllUsersUseCase,
            loginUseCase);

    // --- Casos de uso de Radio ---
    final CreateRadioUseCase createRadioUseCase =
        new CreateRadioService(radioRepository, validator);
    final UpdateRadioUseCase updateRadioUseCase =
        new UpdateRadioService(radioRepository, radioRepository, validator);
    final DeleteRadioUseCase deleteRadioUseCase =
        new DeleteRadioService(radioRepository, radioRepository, validator);
    final GetRadioByIdUseCase getRadioByIdUseCase =
        new GetRadioByIdService(radioRepository, validator);
    final GetAllRadiosUseCase getAllRadiosUseCase = new GetAllRadiosService(radioRepository);

    this.radioController =
        new RadioController(
            createRadioUseCase,
            updateRadioUseCase,
            deleteRadioUseCase,
            getRadioByIdUseCase,
            getAllRadiosUseCase);

    // --- Casos de uso de Reportes (Examen Final) ---
    final DatabaseConfig databaseConfig = buildDatabaseConfig(properties);
    final ReportQueryRepositoryMySQL reportQueryRepository =
        new ReportQueryRepositoryMySQL(
            () -> DatabaseConnectionFactory.createConnection(databaseConfig));
    final List<ReportExporterPort> reportExporters =
        List.of(new JsonReportExporter(), new ExcelReportExporter(), new PdfReportExporter());

    final ExecuteReportQueryUseCase executeReportQueryUseCase =
        new ExecuteReportQueryService(reportQueryRepository);
    final ExportReportUseCase exportReportUseCase =
        new ExportReportService(
            reportExporters,
            Path.of(properties.getOrDefault(REPORT_OUTPUT_DIR, "reports")),
            Clock.systemDefaultZone());
    final NotifyReportUseCase notifyReportUseCase =
        new NotifyReportService(
            emailSender,
            properties.getOrDefault(REPORT_NOTIFICATION_TO, ""),
            Clock.systemDefaultZone());

    this.reportController =
        new ReportController(
            executeReportQueryUseCase, exportReportUseCase, notifyReportUseCase);
  }

  public UserController userController() {
    return userController;
  }

  public RadioController radioController() {
    return radioController;
  }

  public ReportController reportController() {
    return reportController;
  }

  private static Connection buildDatabaseConnection(final AppProperties properties) {
    return DatabaseConnectionFactory.createConnection(buildDatabaseConfig(properties));
  }

  private static DatabaseConfig buildDatabaseConfig(final AppProperties properties) {
    return new DatabaseConfig(
        properties.get(DB_HOST),
        properties.getInt(DB_PORT),
        properties.get(DB_NAME),
        properties.get(DB_USER),
        properties.get(DB_PASSWORD),
        properties.getOrDefault(DB_SSL_MODE, ""));
  }

  private static SmtpConfig buildSmtpConfig(final AppProperties properties) {
    return new SmtpConfig(
        properties.get(SMTP_HOST),
        properties.getInt(SMTP_PORT),
        properties.get(SMTP_USER),
        properties.get(SMTP_PASSWORD),
        properties.get(SMTP_FROM),
        properties.get(SMTP_FROM_NAME));
  }
}