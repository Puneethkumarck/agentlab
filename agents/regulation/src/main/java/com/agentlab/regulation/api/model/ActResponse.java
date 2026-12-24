package com.agentlab.regulation.api.model;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

public record ActResponse(
    String key,
    String shortName,
    String title,
    String identifier,
    LocalDate version,
    URI origin,
    String licence,
    int provisions,
    String jurisdiction,
    String notice,
    List<String> missingAmendments,
    boolean local) {}
