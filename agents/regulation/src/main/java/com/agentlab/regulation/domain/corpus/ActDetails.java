package com.agentlab.regulation.domain.corpus;

import lombok.Builder;

import java.net.URI;
import java.time.LocalDate;

@Builder(toBuilder = true)
public record ActDetails(
    String key,
    String shortName,
    String title,
    String identifier,
    LocalDate version,
    URI origin,
    String licence) {}
