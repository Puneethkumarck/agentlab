package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.ActFormat;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

record Manifest(List<Entry> acts) {

  record Entry(
      String key,
      String shortName,
      String title,
      String identifier,
      LocalDate version,
      URI origin,
      String licence,
      ActFormat format,
      String file,
      String sha256) {}
}
