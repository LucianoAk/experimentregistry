package com.lucianoak.experimentregistry.exception;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.actuate.endpoint.InvalidEndpointRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(EmailAlreadyExistsException.class)
  public ResponseEntity<ErrorResponse> handleEmailAlreadyExists(EmailAlreadyExistsException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(ResearcherNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleResearcherNotFound(ResearcherNotFoundException e) {
    HttpStatus status = HttpStatus.NOT_FOUND;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(WorkflowNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleWorkflowNotFound(WorkflowNotFoundException e) {
    HttpStatus status = HttpStatus.NOT_FOUND;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(DuplicateStatusException.class)
  public ResponseEntity<ErrorResponse> handleDuplicateStatus(DuplicateStatusException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(ExperimentNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleExperimentNotFound(ExperimentNotFoundException e) {
    HttpStatus status = HttpStatus.NOT_FOUND;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(NoStatusAssociatedWithWorkflowException.class)
  public ResponseEntity<ErrorResponse> hendleNoStatusAssociatedWithWorkflow(
      NoStatusAssociatedWithWorkflowException e) {
    HttpStatus status = HttpStatus.BAD_REQUEST;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(StatusNotAssociatedWithWorkflowException.class)
  public ResponseEntity<ErrorResponse> handleStatusNotAssociatedWithWorkflow(
      StatusNotAssociatedWithWorkflowException e) {
    HttpStatus status = HttpStatus.NOT_FOUND;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(DuplicateExperimentTitleException.class)
  public ResponseEntity<ErrorResponse> handleDublicateExperimentTitle(
      DuplicateExperimentTitleException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(ParameterNameAlreadyExistsInExperimentException.class)
  public ResponseEntity<ErrorResponse> handleParameterAlreadyExistsInExperiment(
      ParameterNameAlreadyExistsInExperimentException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(ParameterNotExistsInExperimentException.class)
  public ResponseEntity<ErrorResponse> handleParameterNotExistsInExperiment(
      ParameterNotExistsInExperimentException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(ResearcherCannotBeDeletedException.class)
  public ResponseEntity<ErrorResponse> handleResearcherCannotBeDeleted(
      ResearcherCannotBeDeletedException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    Map<String, String> errors = e.getErrors();

    ErrorResponse errorResponse =
        (errors == null || errors.isEmpty())
            ? new ErrorResponse(status, e.getMessage())
            : new ErrorResponse(status, e.getMessage(), errors);

    return ResponseEntity.status(status).body(errorResponse);
  }

  @ExceptionHandler(AlreadyInLastStatusOfWorkflowException.class)
  public ResponseEntity<ErrorResponse> handleAlreadyInLastStatusOfWorkflow(
      AlreadyInLastStatusOfWorkflowException e) {
    HttpStatus status = HttpStatus.UNPROCESSABLE_CONTENT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(AlreadyInFirstStatusOfWorkflowException.class)
  public ResponseEntity<ErrorResponse> handleAlreadyInFirstStatusOfWorkflow(
      AlreadyInFirstStatusOfWorkflowException e) {
    HttpStatus status = HttpStatus.UNPROCESSABLE_CONTENT;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(WorkflowHasAssociatedExperimentsException.class)
  public ResponseEntity<ErrorResponse> handleWorkflowHasAssociatedExperiments(
      WorkflowHasAssociatedExperimentsException e) {
    HttpStatus status = HttpStatus.BAD_REQUEST;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(ExperimentStatusHasAssociatedExperimentsException.class)
  public ResponseEntity<ErrorResponse> handleExperimentStatusHasAssociatedExperiment(
      ExperimentStatusHasAssociatedExperimentsException e) {
    HttpStatus status = HttpStatus.BAD_REQUEST;
    return ResponseEntity.status(status).body(new ErrorResponse(status, e.getMessage()));
  }

  @ExceptionHandler(InvalidEndpointRequestException.class)
  public ResponseEntity<ErrorResponse> handleAlreadyInFirstStatusOfWorkflow(
      InvalidEndpointRequestException e) {
    HttpStatus status = HttpStatus.CONFLICT;
    return ResponseEntity.status(status)
        .body(new ErrorResponse(status, e.getMessage() + ". " + e.getReason()));
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  public ResponseEntity<ErrorResponse> handleMethodNotSupported(
      HttpRequestMethodNotSupportedException e) {

    HttpStatus status = HttpStatus.NOT_FOUND;

    return ResponseEntity.status(status)
        .body(new ErrorResponse(status, "Request method '" + e.getMethod() + "' is not supported"));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException e) {

    HttpStatus status = HttpStatus.BAD_REQUEST;

    return ResponseEntity.status(status).body(new ErrorResponse(status, "Invalid request body"));
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
    HttpStatus status = HttpStatus.BAD_REQUEST;
    return ResponseEntity.status(status)
        .body(new ErrorResponse(status, "Invalid value for parameter '" + e.getName() + "'"));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
    Map<String, String> errors = new HashMap<>();

    e.getBindingResult()
        .getFieldErrors()
        .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

    HttpStatus status = HttpStatus.BAD_REQUEST;

    return ResponseEntity.status(status)
        .body(new ErrorResponse(status, "Validation failed", errors));
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ResponseEntity<ErrorResponse> handleMissingRequestParameter(
      MissingServletRequestParameterException e) {
    HttpStatus status = HttpStatus.BAD_REQUEST;
    return ResponseEntity.status(status)
        .body(
            new ErrorResponse(
                status, "Required parameter '" + e.getParameterName() + "' is missing"));
  }

  @ExceptionHandler(HandlerMethodValidationException.class)
  public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException e) {
    Map<String, String> errors = new HashMap<>();

    e.getValueResults()
        .forEach(result -> {
          String parameterName = result.getMethodParameter().getParameterName();

          result
              .getResolvableErrors()
              .forEach(error -> {
                String message = error.getDefaultMessage();

                if (parameterName != null && message != null) {
                  errors.put(parameterName, message);
                }
              });
        });

    HttpStatus status = HttpStatus.BAD_REQUEST;

    return ResponseEntity.status(status)
        .body(new ErrorResponse(status, "Validation failed", errors));
  }

  @ExceptionHandler(NoResourceFoundException.class)
  public ResponseEntity<ErrorResponse> handleNoResourceFound(NoResourceFoundException e) {
    HttpStatus status = HttpStatus.NOT_FOUND;

    return ResponseEntity.status(status).body(new ErrorResponse(status, "Resource not found"));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
    log.error("Unexpected error", e);

    HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;

    return ResponseEntity.status(status)
        .body(new ErrorResponse(status, "An unexpected error occurred"));
  }
}
