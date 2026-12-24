package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.ActFormat;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

record Manifest(List<Entry> acts) {

  record Entry(
      String key,
      String shortName,
      String title,
      String identifier,
      LocalDate version,
      URI origin,
      String licence,
      String jurisdiction,
      String notice,
      List<String> missingAmendments,
      boolean local,
      ActFormat format,
      String file,
      String sha256) {

    Entry {
      if (Stream.concat(Stream.of(jurisdiction, notice), missingAmendments.stream())
          .anyMatch(String::isBlank)) {
        throw new IllegalArgumentException(
            "The jurisdiction, the notice or a missing amendment of the act %s is blank"
                .formatted(key));
      }
    }
  }
}
