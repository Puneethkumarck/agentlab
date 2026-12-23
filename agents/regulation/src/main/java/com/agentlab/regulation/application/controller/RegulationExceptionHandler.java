package com.agentlab.regulation.application.controller;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toList;

import com.agentlab.regulation.api.model.ApiError;
import com.agentlab.regulation.application.config.ApiProperties;
import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;
import com.agentlab.regulation.domain.exceptions.ModelUnavailableException;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;
import com.agentlab.regulation.domain.exceptions.SavedRunRefusedException;
import com.agentlab.regulation.domain.exceptions.SavedRunTakenException;
import com.agentlab.regulation.domain.exceptions.SearchTooLongException;
import com.agentlab.regulation.domain.exceptions.UnknownActException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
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
public class RegulationExceptionHandler {

  private static final String SECONDS_UNTIL_THE_NEXT_TRY = "5";

  private final ApiProperties properties;

  @ExceptionHandler(MethodArgumentNotValidException.class)
  ResponseEntity<ApiError> invalidRequest(MethodArgumentNotValidException exception) {
    var errors =
        exception.getBindingResult().getFieldErrors().stream()
            .collect(
                groupingBy(
                    FieldError::getField,
                    mapping(
                        error ->
                            Objects.requireNonNullElse(error.getDefaultMessage(), "is invalid"),
                        toList())));
    log.info("Rejected request fields={}", errors.keySet());
    return badRequest(ErrorCodes.INVALID_REQUEST, "Request validation failed", errors);
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  ResponseEntity<ApiError> unreadableRequest(HttpMessageNotReadableException exception) {
    log.info("Rejected unreadable request: {}", exception.getMessage());
    return badRequest(ErrorCodes.INVALID_REQUEST, "Malformed request body", null);
  }

  @ExceptionHandler(SearchTooLongException.class)
  ResponseEntity<ApiError> searchTooLong(SearchTooLongException exception) {
    log.info("Refused request: {}", exception.getMessage());
    return badRequest(
        ErrorCodes.INVALID_REQUEST, Objects.requireNonNull(exception.getMessage()), null);
  }

  @ExceptionHandler(SavedRunRefusedException.class)
  ResponseEntity<ApiError> savedRunRefused(SavedRunRefusedException exception) {
    log.info("Refused request: {}", exception.getMessage());
    return badRequest(
        ErrorCodes.INVALID_REQUEST, Objects.requireNonNull(exception.getMessage()), null);
  }

  @ExceptionHandler(SavedRunTakenException.class)
  ResponseEntity<ApiError> savedRunTaken(SavedRunTakenException exception) {
    return conflict(ErrorCodes.SAVED_RUN_TAKEN, exception);
  }

  @ExceptionHandler(RunStillGoingException.class)
  ResponseEntity<ApiError> runStillGoing(RunStillGoingException exception) {
    return conflict(ErrorCodes.RUN_STILL_GOING, exception);
  }

  @ExceptionHandler(UnknownActException.class)
  ResponseEntity<ApiError> unknownAct(UnknownActException exception) {
    log.info("Refused request: {}", exception.getMessage());
    return badRequest(ErrorCodes.UNKNOWN_ACT, Objects.requireNonNull(exception.getMessage()), null);
  }

  @ExceptionHandler(LawsNotLoadedException.class)
  ResponseEntity<ApiError> lawsNotLoaded(LawsNotLoadedException exception) {
    log.info("Refused request: {}", exception.getMessage());
    var headers = new HttpHeaders();
    headers.set(HttpHeaders.RETRY_AFTER, SECONDS_UNTIL_THE_NEXT_TRY);
    return error(
        HttpStatus.SERVICE_UNAVAILABLE,
        ErrorCodes.LAWS_NOT_LOADED,
        headers,
        Objects.requireNonNull(exception.getMessage()),
        null);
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

  private ResponseEntity<ApiError> conflict(String code, RuntimeException exception) {
    log.info("Refused request: {}", exception.getMessage());
    return error(
        HttpStatus.CONFLICT,
        code,
        HttpHeaders.EMPTY,
        Objects.requireNonNull(exception.getMessage()),
        null);
  }

  private ResponseEntity<ApiError> badRequest(
      String code, String message, @Nullable Map<String, List<String>> errors) {
    return error(HttpStatus.BAD_REQUEST, code, HttpHeaders.EMPTY, message, errors);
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
