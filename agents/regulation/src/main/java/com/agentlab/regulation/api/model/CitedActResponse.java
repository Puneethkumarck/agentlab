package com.agentlab.regulation.api.model;

import java.net.URI;
import java.time.LocalDate;

public record CitedActResponse(String key, String shortName, LocalDate version, URI origin) {}
