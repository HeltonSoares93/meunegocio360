package br.com.meunegocio360.core.shared.error;

import java.util.List;

public class ErroDeNegocio extends RuntimeException {

  private final int status;
  private final String code;
  private final String title;
  private final List<ProblemResponse.FieldValidationError> errors;

  public ErroDeNegocio(int status, String code, String title, String detail) {
    this(status, code, title, detail, List.of());
  }

  public ErroDeNegocio(
      int status,
      String code,
      String title,
      String detail,
      List<ProblemResponse.FieldValidationError> errors) {
    super(detail);
    this.status = status;
    this.code = code;
    this.title = title;
    this.errors = errors == null ? List.of() : List.copyOf(errors);
  }

  public int getStatus() {
    return status;
  }

  public String getCode() {
    return code;
  }

  public String getTitle() {
    return title;
  }

  public List<ProblemResponse.FieldValidationError> getErrors() {
    return errors;
  }
}
