package com.agentlab.research.api.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
  @JsonSubTypes.Type(value = ExchangeRateSourceResponse.class, name = "exchange_rate"),
  @JsonSubTypes.Type(value = WikipediaSourceResponse.class, name = "wikipedia")
})
public sealed interface SourceResponse
    permits ExchangeRateSourceResponse, WikipediaSourceResponse {}
