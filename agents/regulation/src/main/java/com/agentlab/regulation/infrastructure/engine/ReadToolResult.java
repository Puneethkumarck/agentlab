package com.agentlab.regulation.infrastructure.engine;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReadToolResult(
    String address,
    String pinpoint,
    String articleTitle,
    List<Above> above,
    int part,
    String text,
    List<OtherPart> otherParts,
    @Nullable String note) {

  public record Above(String address, String opening) {}

  public record OtherPart(int part, List<String> holds) {}
}
