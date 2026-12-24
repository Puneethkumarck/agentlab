package com.agentlab.regulation.domain.corpus;

import lombok.Builder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@Builder(toBuilder = true)
public record ActDetails(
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
    ActFormat format) {

  public ActDetails {
    missingAmendments = List.copyOf(missingAmendments);
  }

  public String pinpoint(ProvisionAddress address) {
    return format.pinpoint(shortName, address);
  }
}
