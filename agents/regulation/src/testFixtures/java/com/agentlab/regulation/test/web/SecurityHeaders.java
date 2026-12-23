package com.agentlab.regulation.test.web;

import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import lombok.NoArgsConstructor;

import java.util.List;

import org.springframework.http.ResponseEntity;

@NoArgsConstructor(access = PRIVATE)
public final class SecurityHeaders {

  public static void assertClosedToOtherSites(ResponseEntity<?> response) {
    var headers = response.getHeaders();
    assertThat(headers.get("Content-Security-Policy"))
        .isEqualTo(
            List.of(
                "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; "
                    + "connect-src 'self'; form-action 'none'; base-uri 'none'; "
                    + "frame-ancestors 'none'"));
    assertThat(headers.get("X-Frame-Options")).isEqualTo(List.of("DENY"));
    assertThat(headers.get("X-Content-Type-Options")).isEqualTo(List.of("nosniff"));
    assertThat(headers.get("Referrer-Policy")).isEqualTo(List.of("no-referrer"));
  }
}
