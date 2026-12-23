package com.agentlab.regulation.application.search;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.agentlab.regulation.application.corpus.CorpusReadiness;
import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;
import com.agentlab.regulation.domain.exceptions.SearchTooLongException;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SearchHandlerTest {

  private static final SearchQuery QUERY = new SearchQuery("stock", List.of(), 5);

  @Mock private CorpusReadiness readiness;
  @Mock private ProvisionLookup lookup;
  @InjectMocks private SearchHandler handler;

  @Test
  void shouldGiveWhatTheLookupFinds() {
    // given
    given(lookup.search(QUERY)).willReturn(List.of());

    // when
    var found = handler.search(QUERY);

    // then
    assertThat(found).isEmpty();
    then(readiness).should().refuseUntilStored();
  }

  @Test
  void shouldNotSearchUntilTheLawsAreStored() {
    // given
    var tooEarly = LawsNotLoadedException.of();
    willThrow(tooEarly).given(readiness).refuseUntilStored();

    // when
    var thrown = catchThrowable(() -> handler.search(QUERY));

    // then
    assertThat(thrown).isSameAs(tooEarly);
    then(lookup).should(never()).search(QUERY);
  }

  @Test
  void shouldRefuseWordsThatAreTooLongBeforeItAsksForTheLaws() {
    // given
    var tooLong = SearchTooLongException.forTheModel();
    willThrow(tooLong).given(lookup).refuseTooLong("stock");

    // when
    var thrown = catchThrowable(() -> handler.search(QUERY));

    // then
    assertThat(thrown).isSameAs(tooLong);
    then(readiness).shouldHaveNoInteractions();
  }
}
