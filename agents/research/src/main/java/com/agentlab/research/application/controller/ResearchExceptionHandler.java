package com.agentlab.research.application.controller;

import com.agentlab.research.api.model.ApiError;
import com.agentlab.research.application.config.ApiProperties;
import com.agentlab.research.domain.exceptions.ModelUnavailableException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class ResearchExceptionHandler {

  static final String RUN_ID = "runId";

  private final ApiProperties properties;

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> invalidRequest(MethodArgumentNotValidException exception) {
    log.info("Rejected request: {}", exception.getMessage());
    var errors =
        exception.getBindingResult().getFieldErrors().stream()
            .collect(
                Collectors.groupingBy(
                    FieldError::getField,
                    Collectors.mapping(this::messageOf, Collectors.toList())));
    return error(
        HttpStatus.BAD_REQUEST, ErrorCodes.INVALID_REQUEST, "Request validation failed", errors);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ApiError> unreadableRequest(HttpMessageNotReadableException exception) {
    log.info("Rejected unreadable request: {}", exception.getMessage());
    return error(
        HttpStatus.BAD_REQUEST, ErrorCodes.INVALID_REQUEST, "Malformed request body", null);
  }

  @ExceptionHandler(ModelUnavailableException.class)
  ResponseEntity<ApiError> modelUnavailable(ModelUnavailableException exception) {
    log.error("Model unavailable past the fallback", exception);
    return error(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCodes.MODEL_UNAVAILABLE,
        "The model is unavailable; retry later",
        Map.of(RUN_ID, List.of(exception.runId().value().toString())));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> anyOther(Exception exception) {
    if (exception instanceof ErrorResponse refusal && refusal.getStatusCode().is4xxClientError()) {
      log.info("Rejected request: {}", exception.getMessage());
      var status = HttpStatus.valueOf(refusal.getStatusCode().value());
      var answer = error(status, ErrorCodes.INVALID_REQUEST, status.getReasonPhrase(), null);
      return ResponseEntity.status(status)
          .headers(refusal.getHeaders())
          .contentType(MediaType.APPLICATION_JSON)
          .body(answer.getBody());
    }
    log.error("Internal failure", exception);
    return serverError(ErrorCodes.INTERNAL_ERROR);
  }

  private String messageOf(FieldError error) {
    var message = error.getDefaultMessage();
    return message == null ? "is invalid" : message;
  }

  private ResponseEntity<ApiError> serverError(String code) {
    var status = HttpStatus.INTERNAL_SERVER_ERROR;
    return error(status, code, status.getReasonPhrase(), null);
  }

  private ResponseEntity<ApiError> error(
      HttpStatus status, String code, String message, @Nullable Map<String, List<String>> errors) {
    var body =
        ApiError.builder()
            .code(code)
            .status(status.getReasonPhrase())
            .message(message)
            .details(
                ApiError.Detail.builder()
                    .documentLink(properties.errorDocsUrl() + "#" + code.toLowerCase(Locale.ROOT))
                    .errors(errors)
                    .build())
            .build();
    return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
  }
}
