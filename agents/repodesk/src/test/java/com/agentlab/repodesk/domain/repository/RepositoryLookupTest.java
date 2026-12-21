package com.agentlab.repodesk.domain.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryLookupTest {

  private static final String MAIN = "refs/heads/main";
  private static final RepositoryRead README =
      new RepositoryRead.TextFile("README.md", "https://github.com/acme/shop/README.md", "Shop");

  @Mock private RepositoryProvider provider;

  private RepositoryLookup lookup;

  static Stream<ReadRequest> requestsOutsideTheRepository() {
    return Stream.of(
        new ReadRequest("evil", "shop", "README.md", null, null),
        new ReadRequest("acme", "other", "README.md", null, null),
        new ReadRequest("evil", null, "README.md", null, null),
        new ReadRequest("acme", "shop", "README.md", "refs/pull/7/head", null),
        new ReadRequest("acme", "shop", "README.md", "refs/heads/feature", null),
        new ReadRequest("acme", "shop", "README.md", MAIN, "e748b30"));
  }

  static Stream<SearchRequest> searchesOutsideTheRepository() {
    return Stream.of(
        new SearchRequest("evil", "shop", "limit", null),
        new SearchRequest(null, null, "limit repo:evil/shop", null),
        new SearchRequest(null, null, "limit REPO:evil/shop", null),
        new SearchRequest(null, null, "repo:acme/shop limit repo:evil/shop", null),
        new SearchRequest(null, null, "repo:acme/shop-api limit", null),
        new SearchRequest(null, null, "limit OR org:evil", null),
        new SearchRequest(null, null, "(user:evil limit)", null),
        new SearchRequest(null, null, "-repo:acme/shop limit", null),
        new SearchRequest(null, null, "limit enterprise:evil", null));
  }

  @BeforeEach
  void setUp() {
    var shop = new RepositoryName("acme", "shop");
    lookup = new RepositoryLookup(shop, new RepositoryScope(shop), provider);
  }

  @ParameterizedTest
  @CsvSource(
      value = {"README.md, README.md", "/README.md, README.md", "docs/, docs", "/, ''", "NULL, ''"},
      nullValues = "NULL")
  void shouldReadThePathOfTheConfiguredRepository(String asked, String path) {
    // given
    given(provider.read(path)).willReturn(README);

    // when
    var read = lookup.read(new ReadRequest(null, null, asked, null, null));

    // then
    assertThat(read).isEqualTo(README);
  }

  @Test
  void shouldReadWhenTheRequestNamesTheConfiguredRepositoryAndMain() {
    // given
    given(provider.read("README.md")).willReturn(README);

    // when
    var read = lookup.read(new ReadRequest("Acme", "Shop", "README.md", "main", null));

    // then
    assertThat(read).isEqualTo(README);
  }

  @ParameterizedTest
  @MethodSource("requestsOutsideTheRepository")
  void shouldRefuseToReadAnythingElse(ReadRequest request) {
    // when/then
    assertThatThrownBy(() -> lookup.read(request))
        .isInstanceOf(OutsideRepositoryException.class)
        .hasMessage("Only acme/shop can be read, and only on main");
    then(provider).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "../other/README.md",
        "docs/../../x",
        "..",
        "docs/./x",
        "docs\\..\\x",
        " ../x",
        "docs/.. ",
        "\t..",
        "/ ../x"
      })
  void shouldRefuseAPathThatLeavesItsFolder(String path) {
    // given
    var request = new ReadRequest(null, null, path, null, null);

    // when/then
    assertThatThrownBy(() -> lookup.read(request))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("The path may not hold '.' or '..' segments or a backslash");
    then(provider).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @CsvSource({
    "limit path:docs, limit path:docs",
    "repo:acme/shop limit, limit",
    "limit repo:ACME/Shop, limit",
    "userLimit: 5, userLimit: 5"
  })
  void shouldSearchWithoutTheNameOfTheConfiguredRepository(String asked, String query) {
    // given
    var found = new CodeSearch(1, List.of(new CodeMatch("acme/shop", "README.md", List.of("5"))));
    given(provider.search(query, 1)).willReturn(found);

    // when
    var search = lookup.search(new SearchRequest(null, null, asked, null));

    // then
    assertThat(search).isEqualTo(found);
  }

  @ParameterizedTest
  @MethodSource("searchesOutsideTheRepository")
  void shouldRefuseToSearchAnywhereElse(SearchRequest request) {
    // when/then
    assertThatThrownBy(() -> lookup.search(request)).isInstanceOf(OutsideRepositoryException.class);
    then(provider).shouldHaveNoInteractions();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "  ", "repo:acme/shop"})
  void shouldRefuseAnEmptyQuery(String query) {
    // given
    var request = new SearchRequest(null, null, query, null);

    // when/then
    assertThatThrownBy(() -> lookup.search(request))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("The query is empty");
  }

  @Test
  void shouldRefuseAPageBelowOne() {
    // given
    var request = new SearchRequest(null, null, "limit", 0);

    // when/then
    assertThatThrownBy(() -> lookup.search(request))
        .isInstanceOf(InvalidToolArgumentException.class)
        .hasMessage("The page starts at 1");
  }

  @Test
  void shouldDropMatchesOfOtherRepositories() {
    // given
    var own = new CodeMatch("acme/shop", "README.md", List.of("limit 5"));
    var foreign = new CodeMatch("evil/shop", "README.md", List.of("limit 9"));
    given(provider.search("limit", 2)).willReturn(new CodeSearch(2, List.of(foreign, own)));

    // when
    var search = lookup.search(new SearchRequest(null, null, "limit", 2));

    // then
    assertThat(search).isEqualTo(new CodeSearch(1, List.of(own)));
  }
}
