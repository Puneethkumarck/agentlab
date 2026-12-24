package com.agentlab.regulation.api.model;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

public record CitedActResponse(
    String key,
    String shortName,
    LocalDate version,
    URI origin,
    String jurisdiction,
    String notice,
    List<String> missingAmendments) {}
