package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.DUTIES;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.duties;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.TextEmbedder;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FirstSearchTest {

  private final GivenProvisions given = new GivenProvisions();

  @Mock private ProvisionLookup provisions;
  @Mock private TextEmbedder embedder;
  @InjectMocks private FirstSearch search;

  @Test
  void shouldGiveTheWholeTextsBeforeTheFirstStep() {
    // given
    var found = List.of(result(DUTIES.address().toString()));
    given(embedder.fitsSearch("keeper")).willReturn(true);
    given(provisions.search(new SearchQuery("keeper", List.of("lantern"), 3))).willReturn(found);
    given(provisions.text(DUTIES.address())).willReturn(duties());

    // when
    var results = search.search(new Question("keeper", List.of("lantern")), 3, given);

    // then
    assertThat(results).isEqualTo(found);
    assertThat(given.inFullBefore(1, DUTIES.address())).contains(duties().provision());
  }

  @ParameterizedTest
  @MethodSource
  void shouldSearchWithTheLongestBeginningThatFits(String question, String words) {
    // given
    given(embedder.fitsSearch(words)).willReturn(true);

    // when
    search.search(new Question(question, List.of()), 3, given);

    // then
    then(provisions).should().search(new SearchQuery(words, List.of(), 3));
  }

  static Stream<Arguments> shouldSearchWithTheLongestBeginningThatFits() {
    return Stream.of(
        arguments("a".repeat(400), "a".repeat(400)),
        arguments("a".repeat(400) + " bc", "a".repeat(400)),
        arguments("a".repeat(398) + " bc", "a".repeat(398)),
        arguments("a".repeat(2_000), "a".repeat(400)),
        arguments("a" + "🏮".repeat(200), "a" + "🏮".repeat(199)),
        arguments("too many words", "too many"),
        arguments("toolong", "tool"),
        arguments(" oil\0lamp\n\nand  wick ", "oil lamp and wick"));
  }
}
