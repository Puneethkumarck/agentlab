package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;
import com.agentlab.regulation.domain.search.TextEmbedder;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class FirstSearch {

  private static final int MAX_WORDS_CHARS = 400;
  private static final int BEFORE_THE_FIRST_STEP = 0;
  private static final Pattern SPACES = Pattern.compile("[\\s\\x00]+");

  private final ProvisionLookup provisions;
  private final TextEmbedder embedder;

  public List<SearchResult> search(Question question, int count, GivenProvisions given) {
    var results =
        provisions.search(new SearchQuery(words(question.text()), question.acts(), count));
    results.stream()
        .map(result -> provisions.text(result.address()))
        .forEach(text ->
            given.add(text, text.parts(Integer.MAX_VALUE).getFirst(), BEFORE_THE_FIRST_STEP));
    return results;
  }

  private String words(String question) {
    var words = beginning(SPACES.matcher(question).replaceAll(" ").strip(), MAX_WORDS_CHARS);
    while (!embedder.fitsSearch(words)) {
      words = beginning(words, words.length() - 1);
    }
    return words;
  }

  private static String beginning(String text, int maxChars) {
    if (text.length() <= maxChars) {
      return text;
    }
    var space = text.lastIndexOf(' ', maxChars);
    if (space > 0) {
      return text.substring(0, space);
    }
    var splitsACharacter = Character.isHighSurrogate(text.charAt(maxChars - 1));
    return text.substring(0, splitsACharacter ? maxChars - 1 : maxChars);
  }
}
