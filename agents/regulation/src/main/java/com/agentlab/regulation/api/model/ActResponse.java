package com.agentlab.regulation.api.model;

import java.net.URI;
import java.time.LocalDate;

public record ActResponse(
    String key,
    String shortName,
    String title,
    String identifier,
    LocalDate version,
    URI origin,
    String licence,
    int provisions) {}
