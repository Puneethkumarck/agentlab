package com.agentlab.regulation.test.web;

import static java.util.stream.Collectors.toMap;
import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.http.ResponseEntity;

@NoArgsConstructor(access = PRIVATE)
public final class SecurityHeaders {

  private static final Map<String, List<String>> CLOSED =
      Map.of(
          "Content-Security-Policy",
          List.of(
              "default-src 'none'; script-src 'self'; style-src 'self'; img-src 'self'; "
                  + "connect-src 'self'; form-action 'none'; base-uri 'none'; "
                  + "frame-ancestors 'none'"),
          "X-Frame-Options",
          List.of("DENY"),
          "X-Content-Type-Options",
          List.of("nosniff"),
          "Referrer-Policy",
          List.of("no-referrer"));

  public static void assertClosedToOtherSites(ResponseEntity<?> response) {
    var headers = response.getHeaders();
    var sent =
        CLOSED.keySet().stream()
            .collect(toMap(Function.identity(), name -> headers.getOrEmpty(name)));
    assertThat(sent).isEqualTo(CLOSED);
  }
}
