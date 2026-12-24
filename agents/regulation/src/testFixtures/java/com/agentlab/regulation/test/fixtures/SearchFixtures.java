package com.agentlab.regulation.test.fixtures;

import static java.util.stream.Collectors.toMap;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.answer.Asking;
import com.agentlab.regulation.domain.answer.GivenProvisions;
import com.agentlab.regulation.domain.answer.LookupSizes;
import com.agentlab.regulation.domain.answer.Question;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.search.Embedding;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchResult;
import com.agentlab.regulation.domain.search.SearchableAct;

import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class SearchFixtures {

  public static SearchResult result(String address) {
    var parsed = ProvisionAddress.parse(address);
    return SearchResult.builder()
        .address(parsed)
        .pinpoint(ActFormat.CONSOLIDATED_EU_ACT.pinpoint("The lamps act", parsed))
        .articleTitle("Scope")
        .text("Text of " + address)
        .meaningRank(1)
        .jurisdiction("Land of lamps")
        .build();
  }

  public static SearchResult saying(String text) {
    return result("lamps:" + text.charAt(0)).toBuilder().text(text).build();
  }

  public static SearchResult ranked(
      String address, @Nullable Integer byMeaning, @Nullable Integer byWords) {
    return result(address).toBuilder().meaningRank(byMeaning).wordRank(byWords).build();
  }

  public static Asking askingWithin(List<String> acts, GivenProvisions given) {
    return new Asking(new Question("?", acts), given, 1, new LookupSizes(110, 3, 2));
  }

  public static SearchableAct provisionsAt(String act, int count) {
    var provisions =
        IntStream.rangeClosed(1, count)
            .mapToObj(number -> ProvisionAddress.ofArticle(act, String.valueOf(number)))
            .map(address -> ActFixtures.written(address, ProvisionKind.ARTICLE, "glass", "glass"))
            .toArray(Provision[]::new);
    var entries =
        Arrays.stream(provisions)
            .map(Provision::address)
            .collect(
                toMap(
                    address -> address,
                    address ->
                        new SearchEntry(
                            "glass", List.of(atAngle(Integer.parseInt(address.article()))))));
    return new SearchableAct(ActFixtures.actOf(act, provisions), entries);
  }

  public static SearchableAct provisionsSaying(String act, String... texts) {
    var searched = provisionsAt(act, texts.length);
    var entries =
        searched.entries().entrySet().stream()
            .collect(
                toMap(
                    Map.Entry::getKey,
                    entry ->
                        new SearchEntry(
                            texts[Integer.parseInt(entry.getKey().article()) - 1],
                            entry.getValue().embeddings())));
    return new SearchableAct(searched.act(), entries);
  }

  public static Embedding atAngle(double degrees) {
    var radians = Math.toRadians(degrees);
    List<Float> values =
        IntStream.range(0, 384)
            .mapToObj(index ->
                index == 0
                    ? (float) Math.cos(radians)
                    : index == 1 ? (float) Math.sin(radians) : 0f)
            .toList();
    return new Embedding(values);
  }
}
