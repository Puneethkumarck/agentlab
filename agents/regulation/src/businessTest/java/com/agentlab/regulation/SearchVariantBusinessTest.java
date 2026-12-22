package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "regulation.variant=search")
class SearchVariantBusinessTest extends BusinessTest {

  SearchVariantBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldOfferNoLookupOfTheGraph() {
    // given
    anthropic.stubConversation(notFound("toolu_1", "all of it"));

    // when
    ask(QUESTION);

    // then
    var request = anthropic.messageRequests().getFirst();
    assertThat(request.get("tools").valueStream().map(tool -> tool.get("name").asString()))
        .containsExactly("final_answer", "read_provision", "search_provisions");
    assertThat(request.get("system").toString())
        .doesNotContain("follow_references", "look_up_term");
  }
}
