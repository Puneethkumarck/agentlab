package com.agentlab.coach.application.controller;

import com.agentlab.coach.api.model.ApiError;
import com.agentlab.coach.application.config.ApiProperties;
import com.agentlab.coach.domain.exceptions.ConceptNotFoundException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Locale;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class CoachExceptionHandler {

  private final ApiProperties properties;

  @ExceptionHandler(ConceptNotFoundException.class)
  ResponseEntity<ApiError> unknownConcept(ConceptNotFoundException unknown) {
    log.info("Rejected request: {}", unknown.getMessage());
    return error(HttpStatus.NOT_FOUND, ErrorCodes.CONCEPT_NOT_FOUND, HttpHeaders.EMPTY);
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

  private ResponseEntity<ApiError> error(HttpStatus status, String code, HttpHeaders headers) {
    var body =
        ApiError.builder()
            .code(code)
            .status(status.getReasonPhrase())
            .message(status.getReasonPhrase())
            .details(
                ApiError.Detail.builder()
                    .documentLink(properties.errorDocsUrl() + "#" + code.toLowerCase(Locale.ROOT))
                    .build())
            .build();
    return ResponseEntity.status(status)
        .headers(headers)
        .contentType(MediaType.APPLICATION_JSON)
        .body(body);
  }
}
