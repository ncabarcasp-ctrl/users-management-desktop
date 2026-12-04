package com.jcaa.usersmanagement.domain.enums;

import com.jcaa.usersmanagement.domain.model.ReportParameter;
import java.util.List;

public enum ReportQuery {
  HOSTS_IN_MUSICAL_SHOWS(
      9,
      "Conductores en programas musicales",
      "Enumere todos los conductores que han trabajado en programas musicales."),
  SHOWS_BY_COMPANY(
      18,
      "Programas producidos por una compañía productora",
      "Enumere todos los programas producidos por una compañía productora específica.",
      ReportParameter.text("company_rfc", "RFC de la compañía productora")),
  BROADCASTS_BY_RADIO(
      22,
      "Emisiones realizadas por una radio",
      "Identifique todas las emisiones de programas realizadas por una radio específica.",
      ReportParameter.text("radio_name", "Nombre de la radio")),
  SHOWS_PER_RADIO(
      25,
      "Programas emitidos por cada radio",
      "Cuente cuántos programas han sido emitidos en total por cada radio."),
  REJECTION_RATE_BY_SHOW(
      39,
      "Porcentaje de rechazo de un programa",
      "Encuentre el porcentaje de rechazo para un programa específico.",
      ReportParameter.text("show_name", "Nombre del programa")),
  APPROVAL_RATE_BY_GENRE(
      47,
      "Porcentaje de aprobación por género",
      "Calcule el porcentaje de aprobación para un género de programa específico.",
      ReportParameter.choice(
          "genre", "Género", "PERIODISTICO", "DEPORTIVO", "MUSICAL", "CULTURAL", "VARIEDADES"));

  private final int number;
  private final String title;
  private final String statement;
  private final List<ReportParameter> parameters;

  ReportQuery(
      final int number,
      final String title,
      final String statement,
      final ReportParameter... parameters) {
    this.number = number;
    this.title = title;
    this.statement = statement;
    this.parameters = List.of(parameters);
  }

  public int number() {
    return number;
  }

  public String title() {
    return title;
  }

  public String statement() {
    return statement;
  }

  public List<ReportParameter> parameters() {
    return parameters;
  }
}
