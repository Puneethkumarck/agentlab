package com.agentlab.regulation.test.fixtures;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.api.model.AnswerResponse;
import com.agentlab.regulation.api.model.CitationResponse;
import com.agentlab.regulation.api.model.CitedActResponse;
import com.agentlab.regulation.api.model.ClaimResponse;
import com.agentlab.regulation.api.model.QuestionResponse;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;

import com.github.tomakehurst.wiremock.stubbing.StubMapping;
import lombok.NoArgsConstructor;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class QuestionFixtures {

  public static final String QUESTION = "What does a keeper do before the sale?";
  public static final String CLAIM = "A keeper tests each paper lantern before its sale.";
  public static final CitationResponse TEST_CITED =
      new CitationResponse(
          "lantern:3(1)(a)",
          "Lantern Regulation Art. 3(1)(a)",
          "test each paper lantern before its sale;");
  public static final CitationResponse RECORD_CITED =
      new CitationResponse(
          "lantern:3(1)(b)",
          "Lantern Regulation Art. 3(1)(b)",
          "keep a record that shows:\n(i) the date of the test; and\n(ii) the name of the person who"
              + " tested it.");

  public static final String LANTERN_ISLANDS = "Lantern Islands";
  public static final String LANTERN_NOTICE =
      "The lantern text is made up for tests and has no legal effect.";
  public static final String LANTERN_AMENDMENT = "Act No. 7 of 2026 on lanterns";

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String NOTICE =
      "This is not legal advice. It says what the cited provisions hold in the version named, not"
          + " whether anyone complies with them.";

  public static String read(String id, String address) {
    return toolUse(id, "read_provision", "{\"address\":\"" + address + "\"}");
  }

  public static String readPart(String id, String address, int part) {
    return toolUse(id, "read_provision", "{\"address\":\"" + address + "\",\"part\":" + part + "}");
  }

  public static String searchFor(String id, String words) {
    return toolUse(id, "search_provisions", "{\"words\":\"" + words + "\"}");
  }

  public static String searchIn(String id, String jurisdiction, String words) {
    return toolUse(
        id,
        "search_provisions",
        "{\"words\":\"%s\",\"jurisdiction\":\"%s\"}".formatted(words, jurisdiction));
  }

  public static String claims(String id, String... citations) {
    var cited = Stream.of(citations).map("\"%s\""::formatted).collect(joining(",", "[", "]"));
    return toolUse(
        id,
        "final_answer",
        "{\"claims\":[{\"text\":\"" + CLAIM + "\",\"citations\":" + cited + "}]}");
  }

  public static String notFound(String id, String missing) {
    return toolUse(id, "final_answer", "{\"notFound\":\"" + missing + "\"}");
  }

  public static String notFound(String id, String missing, String outsideAct) {
    return toolUse(
        id,
        "final_answer",
        "{\"notFound\":\"" + missing + "\",\"outsideAct\":\"" + outsideAct + "\"}");
  }

  public static String writtenClaims(String... citations) {
    var cited = Stream.of(citations).map("\"%s\""::formatted).collect(joining(",", "[", "]"));
    return endTurn("{\"claims\":[{\"text\":\"" + CLAIM + "\",\"citations\":" + cited + "}]}");
  }

  public static String writtenNotFound(String missing, String outsideAct) {
    return endTurn("{\"notFound\":\"%s\",\"outsideAct\":\"%s\"}".formatted(missing, outsideAct));
  }

  public static String[] claimsReadBy(String variant, String... addresses) {
    var claims =
        Stream.of(addresses)
            .map("{\"text\":\"The law of %1$s.\",\"citations\":[\"%1$s\"]}"::formatted)
            .collect(joining(",", "{\"claims\":[", "]}"));
    if (variant.equals("one-search")) {
      return new String[] {endTurn(claims)};
    }
    return Stream.concat(
            Stream.of(addresses)
                .map(address -> read("toolu_" + address.replaceAll("\\W", "_"), address)),
            Stream.of(toolUse("toolu_answer", "final_answer", claims)))
        .toArray(String[]::new);
  }

  public static String[] claimsAndNotFoundBy(String variant, String address, String missing) {
    var replies = claimsReadBy(variant, address);
    var both =
        "{\"claims\":[{\"text\":\"%s\",\"citations\":[\"%s\"]}],\"notFound\":\"%s\"}"
            .formatted(CLAIM, address, missing);
    replies[replies.length - 1] =
        variant.equals("one-search") ? endTurn(both) : toolUse("toolu_both", "final_answer", both);
    return replies;
  }

  public static String notFoundBy(String variant, String missing) {
    return variant.equals("one-search")
        ? endTurn("{\"notFound\":\"%s\"}".formatted(missing))
        : notFound("toolu_answer", missing);
  }

  public static String inOneReply(String first, String second) {
    var reply = (ObjectNode) JSON.readTree(first);
    ((ArrayNode) reply.get("content")).add(JSON.readTree(second).get("content").get(0));
    return JSON.writeValueAsString(reply);
  }

  public static ActDetails lantern() {
    return ActDetails.builder()
        .key("lantern")
        .shortName("Lantern Regulation")
        .title("Regulation on paper lanterns, made up for tests")
        .identifier("TEST-LANTERN")
        .version(LocalDate.parse("2026-01-31"))
        .origin(URI.create("https://example.org/lantern"))
        .licence("Made up for tests")
        .jurisdiction(LANTERN_ISLANDS)
        .notice(LANTERN_NOTICE)
        .missingAmendments(List.of(LANTERN_AMENDMENT))
        .format(ActFormat.CONSOLIDATED_EU_ACT)
        .build();
  }

  public static QuestionResponse answered(UUID runId, CitationResponse... citations) {
    return answeredFrom(
        new CitedActResponse(
            "lantern",
            "Lantern Regulation",
            LocalDate.parse("2026-01-31"),
            URI.create("https://example.org/lantern"),
            LANTERN_ISLANDS,
            LANTERN_NOTICE,
            List.of(LANTERN_AMENDMENT)),
        runId,
        citations);
  }

  static QuestionResponse answeredFrom(
      CitedActResponse act, UUID runId, CitationResponse... citations) {
    return QuestionResponse.builder()
        .outcome(RunOutcome.ANSWERED)
        .runId(runId)
        .answer(
            new AnswerResponse(
                List.of(new ClaimResponse(CLAIM, List.of(citations), List.of(act.jurisdiction()))),
                List.of(act),
                NOTICE))
        .build();
  }

  public static QuestionResponse ended(UUID runId, RunOutcome outcome, String code) {
    return QuestionResponse.builder().outcome(outcome).errorCode(code).runId(runId).build();
  }

  public static StubMapping failQuestion(String question) {
    return SharedWireMock.server()
        .stubFor(
            post(urlPathEqualTo(AnthropicStubs.MESSAGES_PATH))
                .withRequestBody(containing(question))
                .atPriority(1)
                .willReturn(aResponse().withStatus(400)));
  }

  public static String follow(String id, String address, String direction) {
    return toolUse(
        id,
        "follow_references",
        "{\"address\":\"%s\",\"direction\":\"%s\"}".formatted(address, direction));
  }

  public static String lookUp(String id, String term) {
    return toolUse(id, "look_up_term", "{\"term\":\"%s\"}".formatted(term));
  }

  public static String lookUp(String id, String term, String act) {
    return toolUse(id, "look_up_term", "{\"term\":\"%s\",\"act\":\"%s\"}".formatted(term, act));
  }
}
