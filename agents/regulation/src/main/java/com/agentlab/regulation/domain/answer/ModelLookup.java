package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ModelLookup {

  private static final int MAX_WORDS_CHARS = 400;

  private final ProvisionLookup provisions;

  public List<ShownProvision> search(
      @Nullable String words, @Nullable String jurisdiction, Asking asking) {
    if (words == null
        || words.isBlank()
        || words.length() > MAX_WORDS_CHARS
        || words.indexOf('\0') >= 0) {
      throw InvalidLookupException.words(MAX_WORDS_CHARS);
    }
    var room = new TextRoom(asking);
    var query =
        new SearchQuery(words, acts(jurisdiction, asking.question()), asking.sizes().results());
    return provisions.search(query).stream().map(result -> shown(result, room)).toList();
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

  private List<String> acts(@Nullable String jurisdiction, Question question) {
    if (jurisdiction == null || jurisdiction.isBlank()) {
      return question.acts();
    }
    var wanted = jurisdiction.strip();
    var held = provisions.heldActs().stream().map(HeldAct::details).toList();
    var acts =
        held.stream()
            .filter(act -> act.jurisdiction().equalsIgnoreCase(wanted))
            .map(ActDetails::key)
            .filter(question::mayUse)
            .toList();
    if (!acts.isEmpty()) {
      return acts;
    }
    var usable =
        held.stream()
            .filter(act -> question.mayUse(act.key()))
            .map(ActDetails::jurisdiction)
            .distinct()
            .toList();
    throw question.acts().isEmpty()
        ? InvalidLookupException.jurisdiction(usable)
        : ActNotAllowedException.jurisdiction(usable);
  }

  private ShownProvision shown(SearchResult result, TextRoom room) {
    if (room.takes(result.text())) {
      room.giveWhole(provisions.text(result.address()));
      return new ShownProvision(result, false);
    }
    return new ShownProvision(result.toBuilder().text(room.shorten(result.text())).build(), true);
  }
}
