package com.agentlab.regulation.api.model;

import java.net.URI;
import java.time.LocalDate;

public record NotPresentActResponse(
    String key,
    String shortName,
    String title,
    String identifier,
    LocalDate version,
    URI origin,
    String licence,
    String jurisdiction) {}
