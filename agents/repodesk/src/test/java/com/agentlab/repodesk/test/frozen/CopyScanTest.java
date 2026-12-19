package com.agentlab.repodesk.test.frozen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.test.github.ProjectData;
import com.agentlab.repodesk.test.github.RepositoryCopy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CopyScanTest {

  private static final ProjectData EMPTY =
      new ProjectData(
          List.of(), List.of(), Map.of(), Map.of(), Map.of(), List.of(), Map.of(), Map.of());

  private final CopyScan scan = new CopyScan(List.of("made.up@corvid-press.com"));

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      value = {
        "Write to kim@acme-mail.com | email",
        "made.up@corvid-press.com or kim@acme-mail.com | email",
        "xmade.up@corvid-press.com | email",
        "kim@example.com.acme-mail.com | email",
        "made.up@corvid-press.com.acme-mail.com | email",
        "https://hooks.slack.com/services/T1/B1/abcdefgh | slack webhook",
        "ghp_abcdefghij0123456789abcd | secret",
        "github_pat_11ABCDEFG0abcdefghijkl | github token",
        "xapp-1-A0123-456-abcdef | slack token",
        "nvapi-abcdefgh12345 | nvidia key",
        "-----BEGIN RSA PRIVATE KEY----- | private key",
        "https://logs.example.com/1?sv=1&sig=abcdefgh%3D | signed address"
      })
  void shouldFindASecretOrPersonalDataInAFile(String line, String rule) {
    // given
    var copy =
        new RepositoryCopy(
            "acme/shop", "c0", Map.of("docs/a.md", ("First\n" + line).getBytes(UTF_8)), EMPTY);

    // when
    var findings = scan.of(copy);

    // then
    assertThat(findings).containsExactly(new Finding(rule, "docs/a.md, line 2"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "made.up@corvid-press.com",
        "From <made.up@corvid-press.com>.",
        "jane@example.com, ops@here.example and bob@mail.example.org.",
        "xapp- and github_pat_ are prefixes"
      })
  void shouldPassMadeUpValues(String line) {
    // given
    var copy = new RepositoryCopy("acme/shop", "c0", Map.of("a.md", line.getBytes(UTF_8)), EMPTY);

    // when
    var findings = scan.of(copy);

    // then
    assertThat(findings).isEmpty();
  }

  @Test
  void shouldLookIntoEveryPartOfTheProject() {
    // given
    var secret = Map.<String, Object>of("id", 7, "number", 7, "body", "Hi\nsk-ant-abcdefgh1234");
    var one = List.of(secret);
    var byNumber = Map.of("7", one);
    var project =
        new ProjectData(
            one,
            one,
            byNumber,
            byNumber,
            byNumber,
            one,
            byNumber,
            Map.of("8", "kim@acme-mail.com"));
    var copy = new RepositoryCopy("acme/shop", "c0", Map.of(), project);

    // when
    var findings = scan.of(copy);

    // then
    assertThat(findings)
        .containsExactly(
            new Finding("secret", "issue 7 body, line 2"),
            new Finding("secret", "pull request 7 body, line 2"),
            new Finding("secret", "CI run 7 body, line 2"),
            new Finding("secret", "comments 7 body, line 2"),
            new Finding("secret", "changed files 7 body, line 2"),
            new Finding("secret", "reviews 7 body, line 2"),
            new Finding("secret", "jobs 7 body, line 2"),
            new Finding("email", "logs 8, line 1"));
  }
}
