package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.SearchFixtures.ranked;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.search.SearchResult;

import java.util.List;

import org.junit.jupiter.api.Test;

class PlacesTest {

  private static final List<SearchResult> RESULTS =
      List.of(
          ranked("mica:36(1)", 2, 3),
          ranked("mica:46(1)", 1, null),
          ranked("mica:3(1)(7)", null, 1),
          ranked("mica:46", 4, 2),
          ranked("mica:46(10)", 5, 5));

  @Test
  void shouldPlaceAProvisionThatIsAResult() {
    // when
    var places = Places.of("mica:36(1)", RESULTS);

    // then
    assertThat(places).isEqualTo(new Places("mica:36(1)", 1, 2, 3));
  }

  @Test
  void shouldPlaceAPointWhereTheBestResultThatHoldsItStands() {
    // when
    var places = Places.of("mica:46(1)(a)", RESULTS);

    // then
    assertThat(places).isEqualTo(new Places("mica:46(1)(a)", 2, 1, 2));
  }

  @Test
  void shouldNotCountAResultThatIsOnlyAPart() {
    // when
    var places = Places.of("mica:3(1)", RESULTS);

    // then
    assertThat(places).isEqualTo(new Places("mica:3(1)", null, null, null));
  }

  @Test
  void shouldNotTakeAnotherActForTheSame() {
    // when
    var places = Places.of("emd:36(1)", RESULTS);

    // then
    assertThat(places).isEqualTo(new Places("emd:36(1)", null, null, null));
  }
}
