package com.agentlab.repodesk.infrastructure.client.github;

import static com.agentlab.repodesk.test.github.StandInGitHub.BLOB;
import static com.agentlab.repodesk.test.github.StandInGitHub.READ;
import static com.agentlab.repodesk.test.github.StandInGitHub.SEARCH;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.AgentIntegrationTest;
import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubResponseException;
import com.agentlab.repodesk.domain.exceptions.GitHubServerException;
import com.agentlab.repodesk.domain.exceptions.PathNotFoundException;
import com.agentlab.repodesk.domain.repository.CodeMatch;
import com.agentlab.repodesk.domain.repository.CodeSearch;
import com.agentlab.repodesk.domain.repository.FolderEntry;
import com.agentlab.repodesk.domain.repository.RepositoryProvider;
import com.agentlab.repodesk.domain.repository.RepositoryRead;
import com.agentlab.repodesk.test.config.StandIns;
import com.agentlab.repodesk.test.github.GitHubCall;
import com.agentlab.repodesk.test.github.StandInGitHub;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

class GitHubMcpAdapterIntegrationTest extends AgentIntegrationTest {

  private static final StandInGitHub gitHub = StandInGitHub.start();

  @Autowired private RepositoryProvider adapter;

  @DynamicPropertySource
  static void standInGitHub(DynamicPropertyRegistry registry) {
    StandIns.registerGitHub(registry, gitHub);
  }

  @BeforeEach
  void resetGitHub() {
    gitHub.reset();
  }

  @Test
  void shouldReadAFileOnMainWithItsLinkAtTheCommit() {
    // given
    gitHub.addFile("docs/how to pay?.md", "By card.");
    var expected =
        new RepositoryRead.TextFile(
            "docs/how to pay?.md", BLOB + "docs/how%20to%20pay%3F.md", "By card.");
    var call =
        new GitHubCall(
            READ,
            Map.of(
                "owner", "acme",
                "repo", "shop",
                "path", "docs/how to pay?.md",
                "ref", "refs/heads/main",
                "fields", List.of("type", "path", "size")));

    // when
    var read = adapter.read("docs/how to pay?.md");

    // then
    assertThat(read).isEqualTo(expected);
    assertThat(gitHub.calls()).containsExactly(call);
  }

  @Test
  void shouldListAFolder() {
    // given
    var expected =
        new RepositoryRead.Folder(
            "docs",
            "https://github.com/acme/shop/tree/main/docs",
            List.of(
                new FolderEntry("docs/adr", true, 0), new FolderEntry("docs/logo.png", false, 21)));

    // when
    var read = adapter.read("docs");

    // then
    assertThat(read).isEqualTo(expected);
  }

  @Test
  void shouldListTheRoot() {
    // when
    var read = adapter.read("");

    // then
    assertThat(read.url()).isEqualTo("https://github.com/acme/shop/tree/main");
  }

  @Test
  void shouldNotHandOnABinaryFile() {
    // given
    var expected =
        new RepositoryRead.BinaryFile("docs/logo.png", BLOB + "docs/logo.png", "image/png");

    // when
    var read = adapter.read("docs/logo.png");

    // then
    assertThat(read).isEqualTo(expected);
  }

  @Test
  void shouldSayWhenAPathDoesNotExist() {
    // when/then
    assertThatThrownBy(() -> adapter.read("docs/missing.md"))
        .isInstanceOf(PathNotFoundException.class)
        .hasMessage("Nothing on main at docs/missing.md");
  }

  @Test
  void shouldNameSimilarPathsWhenGitHubFindsSome() {
    // when/then
    assertThatThrownBy(() -> adapter.read("CheckoutLimits.java"))
        .isInstanceOf(PathNotFoundException.class)
        .hasMessage(
            "Nothing on main at CheckoutLimits.java; similar paths:"
                + " src/main/java/com/acme/shop/CheckoutLimits.java");
  }

  @Test
  void shouldSearchTheRepository() {
    // given
    for (var number = 10; number < 20; number++) {
      gitHub.addFile("m" + number + ".md", "MAX_ITEMS, MAX_ITEMS and MAX_ITEMS");
    }
    var expected =
        new CodeSearch(
            11,
            List.of(
                new CodeMatch(
                    "acme/shop",
                    "src/main/java/com/acme/shop/CheckoutLimits.java",
                    List.of(
                        "\nfinal class CheckoutLimits {\n\n  static final int MAX_ITEMS = 40;\n\n"
                            + "  static boolean allows(int items) {\n"
                            + "    return items > 0 && items <= MAX_ITEMS;"))));
    var call =
        new GitHubCall(
            SEARCH,
            Map.of(
                "query",
                "repo:acme/shop MAX_ITEMS",
                "page",
                2,
                "perPage",
                10,
                "fields",
                List.of("path", "repository", "text_matches")));

    // when
    var search = adapter.search("MAX_ITEMS", 2);

    // then
    assertThat(search).isEqualTo(expected);
    assertThat(gitHub.calls()).containsExactly(call);
  }

  @Test
  void shouldFindNothingWhenTheResultHoldsNoItems() {
    // given
    gitHub.answerOnce(SEARCH, "{\"total_count\":0,\"incomplete_results\":false}");

    // when
    var search = adapter.search("zebra", 1);

    // then
    assertThat(search).isEqualTo(new CodeSearch(0, List.of()));
  }

  @Test
  void shouldNameTheReasonWhenGitHubRefusesASearch() {
    // given
    gitHub.refuseOnce(SEARCH, "unable to parse query!");

    // when/then
    assertThatThrownBy(() -> adapter.search("((", 1))
        .isInstanceOf(GitHubClientException.class)
        .hasMessage("GitHub refused search_code: unable to parse query!");
  }

  @Test
  void shouldNameTheReasonWhenGitHubRefusesARead() {
    // given
    gitHub.refuseOnce(READ, "401 Bad credentials []");

    // when/then
    assertThatThrownBy(() -> adapter.read("README.md"))
        .isInstanceOf(GitHubClientException.class)
        .hasMessage("GitHub refused get_file_contents: 401 Bad credentials []");
  }

  @Test
  void shouldReportAnAnswerItCannotRead() {
    // given
    gitHub.answerOnce(READ, "not JSON");

    // when/then
    assertThatThrownBy(() -> adapter.read("README.md"))
        .isInstanceOf(GitHubResponseException.class)
        .hasMessage("Unexpected result of get_file_contents: unreadable JSON");
  }

  @Test
  void shouldTryTwiceMoreWhenTheServerFails() {
    // given
    gitHub.failCalls(2);

    // when
    var read = adapter.read("docs/logo.png");

    // then
    assertThat(read.path()).isEqualTo("docs/logo.png");
  }

  @Test
  void shouldFailWhenTheServerKeepsFailing() {
    // given
    gitHub.failCalls(3);

    // when/then
    assertThatThrownBy(() -> adapter.read("README.md"))
        .isInstanceOf(GitHubServerException.class)
        .hasMessage("GitHub's MCP server is unavailable for get_file_contents");
    assertThat(gitHub.calls()).isEmpty();
  }

  @Test
  void shouldCutALongRefusal() {
    // given
    gitHub.refuseOnce(SEARCH, "x".repeat(600));

    // when/then
    assertThatThrownBy(() -> adapter.search("limit", 1))
        .isInstanceOf(GitHubClientException.class)
        .hasMessage("GitHub refused search_code: " + "x".repeat(500));
  }

  @Test
  void shouldNameAtMostTenSimilarPaths() {
    // given
    var paths =
        IntStream.range(10, 22)
            .mapToObj(number -> "\"m" + number + "/build.gradle\"")
            .collect(Collectors.joining(","));
    gitHub.answerOnce(
        READ,
        "Resolved potential matches in the repository tree (resolved refs: {}, matching files: ["
            + paths
            + "]).");

    // when/then
    assertThatThrownBy(() -> adapter.read("build.gradle"))
        .isInstanceOf(PathNotFoundException.class)
        .hasMessageContaining("m19/build.gradle")
        .hasMessageNotContaining("m20/build.gradle");
  }
}
