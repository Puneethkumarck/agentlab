package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.ApiError;
import com.agentlab.coach.application.config.ApiProperties;
import com.agentlab.coach.domain.exceptions.ConceptNotFoundException;
import com.agentlab.coach.domain.exceptions.MemoryNotFoundException;
import com.agentlab.coach.domain.exceptions.ModelUnavailableException;
import com.agentlab.coach.domain.exceptions.QuestionAlreadyAnsweredException;
import com.agentlab.coach.domain.exceptions.QuestionNotAskedException;
import com.agentlab.coach.domain.exceptions.QuestionNotFoundException;
import com.agentlab.coach.domain.exceptions.SessionAlreadyOpenException;
import com.agentlab.coach.domain.exceptions.SessionClosedException;
import com.agentlab.coach.domain.exceptions.SessionNotFoundException;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;
import com.agentlab.coach.domain.exceptions.TurnNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class CoachExceptionHandler {

  private final ApiProperties properties;

  @ExceptionHandler(HandlerMethodValidationException.class)
  ResponseEntity<ApiError> invalidRequest(HandlerMethodValidationException exception) {
    var errors = new TreeMap<String, List<String>>();
    exception
        .getParameterValidationResults()
        .forEach(result -> {
          if (result instanceof ParameterErrors body) {
            body.getFieldErrors()
                .forEach(error -> add(errors, error.getField(), error.getDefaultMessage()));
          } else {
            result
                .getResolvableErrors()
                .forEach(error ->
                    add(
                        errors,
                        Objects.requireNonNullElse(
                            result.getMethodParameter().getParameterName(), "request"),
                        error.getDefaultMessage()));
          }
        });
    log.info("Rejected request fields={}", errors.keySet());
    return invalid("Request validation failed", errors);
  }

  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  ResponseEntity<ApiError> wrongType(MethodArgumentTypeMismatchException exception) {
    log.info("Rejected request field={}", exception.getName());
    return invalid(
        "Request validation failed", Map.of(exception.getName(), List.of("is malformed")));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ApiError> unreadableRequest(HttpMessageNotReadableException exception) {
    log.info("Rejected unreadable request: {}", exception.getMessage());
    return invalid("Malformed request body", null);
  }

  @ExceptionHandler(ConceptNotFoundException.class)
  ResponseEntity<ApiError> unknownConcept(ConceptNotFoundException unknown) {
    log.info("Rejected request: {}", unknown.getMessage());
    return error(HttpStatus.NOT_FOUND, ErrorCodes.CONCEPT_NOT_FOUND, HttpHeaders.EMPTY);
  }

  @ExceptionHandler(SessionNotFoundException.class)
  ResponseEntity<ApiError> unknownSession(SessionNotFoundException unknown) {
    return refused(HttpStatus.NOT_FOUND, ErrorCodes.SESSION_NOT_FOUND, unknown, null);
  }

  @ExceptionHandler(TurnNotFoundException.class)
  ResponseEntity<ApiError> unknownTurn(TurnNotFoundException unknown) {
    return refused(HttpStatus.NOT_FOUND, ErrorCodes.TURN_NOT_FOUND, unknown, null);
  }

  @ExceptionHandler(MemoryNotFoundException.class)
  ResponseEntity<ApiError> unknownMemory(MemoryNotFoundException unknown) {
    return refused(HttpStatus.NOT_FOUND, ErrorCodes.MEMORY_NOT_FOUND, unknown, null);
  }

  @ExceptionHandler(QuestionNotFoundException.class)
  ResponseEntity<ApiError> unknownQuestion(QuestionNotFoundException unknown) {
    return refused(HttpStatus.NOT_FOUND, ErrorCodes.QUESTION_NOT_FOUND, unknown, null);
  }

  @ExceptionHandler(QuestionAlreadyAnsweredException.class)
  ResponseEntity<ApiError> questionAlreadyAnswered(QuestionAlreadyAnsweredException refused) {
    return refused(HttpStatus.CONFLICT, ErrorCodes.QUESTION_ALREADY_ANSWERED, refused, null);
  }

  @ExceptionHandler(QuestionNotAskedException.class)
  ResponseEntity<ApiError> questionNotAsked(QuestionNotAskedException refused) {
    return refused(HttpStatus.CONFLICT, ErrorCodes.QUESTION_NOT_ASKED, refused, null);
  }

  @ExceptionHandler(SessionAlreadyOpenException.class)
  ResponseEntity<ApiError> alreadyOpen(SessionAlreadyOpenException refusal) {
    var open = Map.of("openSession", List.of(refusal.open().toString()));
    return refused(HttpStatus.CONFLICT, ErrorCodes.SESSION_ALREADY_OPEN, refusal, open);
  }

  @ExceptionHandler(SessionClosedException.class)
  ResponseEntity<ApiError> closed(SessionClosedException refusal) {
    return refused(HttpStatus.CONFLICT, ErrorCodes.SESSION_CLOSED, refusal, null);
  }

  @ExceptionHandler(TurnInProgressException.class)
  ResponseEntity<ApiError> turnInProgress(TurnInProgressException refusal) {
    return refused(HttpStatus.CONFLICT, ErrorCodes.TURN_IN_PROGRESS, refusal, null);
  }

  @ExceptionHandler(ModelUnavailableException.class)
  ResponseEntity<ApiError> modelUnavailable(ModelUnavailableException exception) {
    log.error("Model unavailable past the fallback", exception);
    return error(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCodes.MODEL_UNAVAILABLE,
        HttpHeaders.EMPTY,
        "The model is unavailable; retry later",
        Map.of("runId", List.of(exception.runId().value().toString())));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ApiError> anyOther(Exception exception) {
    if (exception instanceof ErrorResponse refusal && refusal.getStatusCode().is4xxClientError()) {
      log.info("Rejected request: {}", exception.getMessage());
      return error(
          HttpStatus.valueOf(refusal.getStatusCode().value()),
          ErrorCodes.INVALID_REQUEST,
          refusal.getHeaders());
    }
    log.error("Internal failure", exception);
    return error(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCodes.INTERNAL_ERROR, HttpHeaders.EMPTY);
  }

  private static void add(
      Map<String, List<String>> errors, String field, @Nullable String message) {
    errors
        .computeIfAbsent(field, name -> new ArrayList<>())
        .add(Objects.requireNonNullElse(message, "is invalid"));
  }

  private ResponseEntity<ApiError> invalid(
      String message, @Nullable Map<String, List<String>> errors) {
    return error(
        HttpStatus.BAD_REQUEST, ErrorCodes.INVALID_REQUEST, HttpHeaders.EMPTY, message, errors);
  }

  private ResponseEntity<ApiError> refused(
      HttpStatus status,
      String code,
      RuntimeException refusal,
      @Nullable Map<String, List<String>> errors) {
    log.info("Refused request: {}", refusal.getMessage());
    return error(
        status, code, HttpHeaders.EMPTY, Objects.requireNonNull(refusal.getMessage()), errors);
  }

  private ResponseEntity<ApiError> error(HttpStatus status, String code, HttpHeaders headers) {
    return error(status, code, headers, status.getReasonPhrase(), null);
  }

  private ResponseEntity<ApiError> error(
      HttpStatus status,
      String code,
      HttpHeaders headers,
      String message,
      @Nullable Map<String, List<String>> errors) {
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
    return ResponseEntity.status(status)
        .headers(headers)
        .contentType(MediaType.APPLICATION_JSON)
        .body(body);
  }
}
