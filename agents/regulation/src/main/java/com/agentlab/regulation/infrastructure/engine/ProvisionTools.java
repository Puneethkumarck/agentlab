package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.Asking;
import com.agentlab.regulation.domain.answer.ModelLookup;
import com.agentlab.regulation.domain.answer.ShownProvision;
import com.agentlab.regulation.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProvisionTools {

  static final String READ_BEFORE_CITING =
      "A shortened text is only a lead. Read the provision with read_provision before you cite it.";
  private static final String MORE_PARTS =
      "This is one part. Call read_provision with the same address and another part for the rest."
          + " Until you have every part, cite only provisions that are whole in the parts you have.";

  private final ModelLookup lookup;
  private final AnswerProperties properties;
  private final ToolMapper mapper;

  @Tool(
      name = "search_provisions",
      description =
          "Finds provisions by meaning and by words, the best first, each with its address. Use it"
              + " to find where the law speaks about something. A text marked as shortened must be"
              + " read with read_provision before it is cited. Search again with the law's own"
              + " words when the results miss the point.")
  public SearchToolResult searchProvisions(
      @ToolParam(
              required = false,
              description = "What the provision is about, in a few words, at most 400 characters")
          @Nullable String words,
      @ToolParam(
              required = false,
              description =
                  "The jurisdiction to search in, as the list of acts names it; leave it out to"
                      + " search them all")
          @Nullable String jurisdiction,
      ToolContext context) {
    var shown = lookup.search(words, jurisdiction, asking(context));
    return new SearchToolResult(
        shown.stream().map(mapper::toResult).toList(),
        shown.stream().anyMatch(ShownProvision::shortened) ? READ_BEFORE_CITING : null);
  }

  @Tool(
      name = "read_provision",
      description =
          "Reads one provision by its address: an article, a paragraph with its points, or one"
              + " point, with the opening words of what it stands in. Use it for a shortened search"
              + " result, or for a provision that another one names. A long provision comes in"
              + " parts.")
  public ReadToolResult readProvision(
      @ToolParam(
              required = false,
              description = "The address as a tool returned it, such as act:12(3)(b)")
          @Nullable String address,
      @ToolParam(
              required = false,
              description = "Which part of a long provision; leave it out for the first")
          @Nullable Integer part,
      ToolContext context) {
    var shown = lookup.read(address, part, asking(context));
    var pinpoint = AnswerRunContext.from(context).acts().pinpoint(shown.provision().address());
    return mapper.toResult(shown, pinpoint, shown.isWhole() ? null : MORE_PARTS);
  }

  private Asking asking(ToolContext context) {
    return AnswerRunContext.from(context).asking(properties.tools().sizes());
  }
}
