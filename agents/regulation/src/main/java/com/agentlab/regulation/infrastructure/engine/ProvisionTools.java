package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionPart;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.search.FoundProvision;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.OtherPart;
import com.agentlab.regulation.infrastructure.engine.SearchToolResult.Found;
import com.agentlab.regulation.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ProvisionTools {

  private static final int MAX_WORDS_CHARS = 400;
  private static final String READ_BEFORE_CITING =
      "A shortened text is only a lead. Read the provision with read_provision before you cite it.";
  private static final String MORE_PARTS =
      "This is one part. Call read_provision with the same address and another part for the rest."
          + " Until you have every part, cite only provisions that are whole in the parts you have.";

  private final ProvisionLookup lookup;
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
      ToolContext context) {
    if (words == null
        || words.isBlank()
        || words.length() > MAX_WORDS_CHARS
        || words.indexOf('\0') >= 0) {
      throw InvalidLookupException.words(MAX_WORDS_CHARS);
    }
    var run = AnswerRunContext.from(context);
    var sizes = properties.tools();
    var query = new SearchQuery(words, run.question().acts(), sizes.searchResults());
    var results =
        lookup.find(query, sizes.resultMaxChars()).stream()
            .map(found -> shown(found, run))
            .toList();
    return new SearchToolResult(
        results, results.stream().anyMatch(Found::shortened) ? READ_BEFORE_CITING : null);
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
    var run = AnswerRunContext.from(context);
    var wanted =
        ProvisionAddress.read(address == null ? "" : address)
            .orElseThrow(InvalidLookupException::address);
    if (!run.question().mayUse(wanted.act())) {
      throw ActNotAllowedException.of(wanted.toString(), run.question().acts());
    }
    var reading = lookup.read(wanted);
    var parts = reading.text().parts(properties.tools().resultMaxChars());
    var number = part == null ? 1 : part;
    if (number < 1 || number > parts.size()) {
      throw InvalidLookupException.part(wanted.toString(), parts.size());
    }
    var shown = parts.get(number - 1);
    var above = reading.above().stream().filter(held -> !held.opening().isBlank()).toList();
    above.stream().map(HeldProvision::opening).forEach(run.given()::addShown);
    run.given().add(reading.text(), shown, run.step());
    return ReadToolResult.builder()
        .address(wanted.toString())
        .pinpoint(run.acts().pinpoint(wanted))
        .articleTitle(reading.text().provision().articleTitle())
        .above(above.stream().map(mapper::toAbove).toList())
        .part(number)
        .text(shown.text())
        .otherParts(otherParts(parts, number))
        .note(parts.size() > 1 ? MORE_PARTS : null)
        .build();
  }

  private Found shown(FoundProvision found, AnswerRunContext run) {
    var result = found.result();
    var whole = found.whole();
    var text = whole == null ? shortened(result.text()) : whole.text();
    if (whole == null) {
      run.given().addShown(text);
    } else {
      run.given().add(whole, whole.parts(Integer.MAX_VALUE).getFirst(), run.step());
    }
    return Found.builder()
        .address(result.address().toString())
        .pinpoint(result.pinpoint())
        .articleTitle(result.articleTitle())
        .text(text)
        .shortened(whole == null)
        .build();
  }

  private String shortened(String text) {
    var length = Math.min(text.length(), properties.tools().shortenedChars());
    return text.substring(0, length).stripTrailing() + " …";
  }

  private List<OtherPart> otherParts(List<ProvisionPart> parts, int shown) {
    return IntStream.rangeClosed(1, parts.size())
        .filter(number -> number != shown)
        .mapToObj(number ->
            new OtherPart(
                number, parts.get(number - 1).holds().stream().map(mapper::toText).toList()))
        .toList();
  }
}
