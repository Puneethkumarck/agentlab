package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelLookup {

  private static final int MAX_WORDS_CHARS = 400;

  private final ProvisionLookup provisions;

  public List<ShownProvision> search(@Nullable String words, Asking asking) {
    if (words == null
        || words.isBlank()
        || words.length() > MAX_WORDS_CHARS
        || words.indexOf('\0') >= 0) {
      throw InvalidLookupException.words(MAX_WORDS_CHARS);
    }
    var sizes = asking.sizes();
    var left = sizes.resultMaxChars();
    var shown = new ArrayList<ShownProvision>();
    for (var result :
        provisions.search(new SearchQuery(words, asking.question().acts(), sizes.results()))) {
      var length = result.text().length();
      var whole = length <= Math.max(left, sizes.shortenedChars());
      left -= whole ? length : 0;
      shown.add(whole ? whole(result, asking) : shortened(result, asking));
    }
    return List.copyOf(shown);
  }

  public ShownPart read(@Nullable String address, @Nullable Integer part, Asking asking) {
    var wanted =
        ProvisionAddress.read(address == null ? "" : address)
            .orElseThrow(InvalidLookupException::address);
    if (!asking.question().mayUse(wanted.act())) {
      throw ActNotAllowedException.of(wanted.toString(), asking.question().acts());
    }
    var reading = provisions.read(wanted);
    var parts = reading.text().parts(asking.sizes().resultMaxChars());
    var number = part == null ? 1 : part;
    if (number < 1 || number > parts.size()) {
      throw InvalidLookupException.part(wanted.toString(), parts.size());
    }
    var above = reading.above().stream().filter(held -> !held.opening().isBlank()).toList();
    above.stream().map(HeldProvision::opening).forEach(asking.given()::addShown);
    asking.given().add(reading.text(), parts.get(number - 1), asking.step());
    return new ShownPart(reading.text().provision(), above, number, parts);
  }

  private ShownProvision whole(SearchResult result, Asking asking) {
    var text = provisions.text(result.address());
    asking.given().add(text, text.parts(Integer.MAX_VALUE).getFirst(), asking.step());
    return new ShownProvision(result, false);
  }

  private static ShownProvision shortened(SearchResult result, Asking asking) {
    var text = result.text().substring(0, asking.sizes().shortenedChars()).stripTrailing() + " …";
    asking.given().addShown(text);
    return new ShownProvision(result.toBuilder().text(text).build(), true);
  }
}
