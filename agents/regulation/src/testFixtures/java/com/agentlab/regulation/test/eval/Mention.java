package com.agentlab.regulation.test.eval;

import com.agentlab.regulation.domain.corpus.Act;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.regex.Pattern;

public record Mention(String from, int position, String words) {

  private static final Pattern NAMES_A_PLACE =
      Pattern.compile(
          "\\b(?:Articles?|[Pp]aragraphs?|[Pp]oints?|Titles?|Chapters?|Annex(?:es)?|Sections?)"
              + " (?:\\d+[a-z]?\\b|\\([0-9a-z]+\\)|[IVX]+\\b|[A-Z]\\b)"
              + "|\\b(?:[Tt]his|that) (?:Title|Chapter)\\b"
              + "|\\b(?:that|those) (?:Article|paragraph|point)s?\\b(?! \\(?\\d)");

  public static List<Mention> allIn(Act act) {
    return act.provisions().stream()
        .flatMap(provision ->
            NAMES_A_PLACE
                .matcher(provision.ownText())
                .results()
                .map(named ->
                    new Mention(provision.address().toString(), named.start(), named.group())))
        .toList();
  }

  public static List<Mention> draw(Act act, long seed, int count) {
    var mentions = new ArrayList<>(allIn(act));
    Collections.shuffle(mentions, new Random(seed));
    return List.copyOf(mentions.subList(0, count));
  }
}
