package com.agentlab.regulation.test.fixtures;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.OTHER_LAW;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.TEST;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.domain.answer.Claim;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.GivenProvisions;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerFixtures {

  public static final int STEP_OF_THE_ANSWER = 2;

  public static GivenProvisions givenTheTestAndTheOtherLaw() {
    var given = new GivenProvisions();
    List.of(TEST, OTHER_LAW).forEach(provision -> give(given, provision));
    return given;
  }

  public static FinalAnswer claiming(String text, String... citations) {
    return new FinalAnswer(List.of(new Claim(text, List.of(citations))), null, null);
  }

  public static CitedClaim claimCiting(String... addresses) {
    return new CitedClaim(
        "Tested.",
        Stream.of(addresses)
            .map(address -> new Citation(ProvisionAddress.parse(address), address, "the text"))
            .toList());
  }

  public static FinalAnswer missing(String part, @Nullable String outsideAct) {
    return new FinalAnswer(List.of(), part, outsideAct);
  }

  private static void give(GivenProvisions given, HeldProvision provision) {
    var text = ProvisionText.of(List.of(provision));
    given.add(text, text.parts(4_000).getFirst(), 1);
  }
}
