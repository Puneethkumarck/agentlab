package com.agentlab.coach;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.checked;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposed;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.proposing;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.answered;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.reply;
import static com.agentlab.coach.test.fixtures.ReplyFixtures.showProgress;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.ProgressResponse;
import com.agentlab.coach.api.model.ProgressResponse.ConceptProgressResponse;
import com.agentlab.coach.domain.mastery.KnowledgeTracing;
import com.agentlab.coach.domain.review.Rating;
import com.agentlab.coach.test.config.MovableClockConfiguration;
import com.agentlab.platform.test.clock.MovableClock;

import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

@Import(MovableClockConfiguration.class)
class ProgressBusinessTest extends BusinessTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final ConceptProgressResponse NEW_WIND =
      ConceptProgressResponse.builder()
          .id("wind")
          .title("Reading the wind")
          .mastery(0.2)
          .state("READY")
          .waitsFor(List.of())
          .build();
  private static final ConceptProgressResponse NEW_LAUNCH =
      ConceptProgressResponse.builder()
          .id("launch")
          .title("Launching")
          .mastery(0.2)
          .state("WAITING")
          .waitsFor(List.of("wind"))
          .build();

  @Autowired private MovableClock clock;

  ProgressBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeEach
  void backToMonday() {
    clock.reset();
  }

  @Test
  void shouldShowANewLearnerWhatIsReadyAndWhatWaits() {
    // when
    var progress = coach.progress(learner);

    // then
    assertThat(progress).isEqualTo(new ProgressResponse(0, List.of(NEW_WIND, NEW_LAUNCH)));
  }

  @Test
  void shouldShowAMasteredConceptItsDueQuestionsAndWhatIsReadyNext() {
    // given
    review("wind-sign", 1, 1);
    review("wind-steady", 1, 2);
    clock.advance(Duration.ofDays(30));

    // when
    var progress = coach.progress(learner);

    // then
    var mastery = KnowledgeTracing.mastery(List.of(Rating.GOOD, Rating.GOOD));
    assertThat(progress)
        .isEqualTo(
            new ProgressResponse(
                2,
                List.of(
                    NEW_WIND.toBuilder().mastery(mastery).state("MASTERED").dueQuestions(2).build(),
                    NEW_LAUNCH.toBuilder().state("READY").waitsFor(List.of()).build())));
  }

  @Test
  void shouldNotShowOneLearnerTheProgressOfAnother() {
    // given
    review("wind-sign", 1, 1);
    review("wind-steady", 1, 2);

    // when
    var progress = coach.progress(learner + "-2");

    // then
    assertThat(progress).isEqualTo(new ProgressResponse(0, List.of(NEW_WIND, NEW_LAUNCH)));
  }

  @Test
  void shouldShowTheModelTheProgressOfTheLearnerOfTheTurn() {
    // given
    review("wind-sign", 1, 1);
    forgetEarlierModelCalls();
    anthropic.stubConversation(showProgress("toolu_1"), reply("toolu_2", "Go on with the wind."));

    // when
    var turn = coach.send(coach.open(learner), "What should I study next?");

    // then
    assertThat(turn).isEqualTo(answered(turn.runId(), "Go on with the wind."));
    assertThat(toolResult(1))
        .isEqualTo(
            JSON.readTree(
                """
                {"dueQuestions": 0, "concepts": [
                  {"id": "wind", "state": "READY", "masteryPercent": 73, "waitsFor": [],
                   "dueQuestions": 0},
                  {"id": "launch", "state": "WAITING", "masteryPercent": 20,
                   "waitsFor": ["wind"], "dueQuestions": 0}]}
                """));
    assertThat(anthropic.messageRequests().getFirst().get("tools").valueStream())
        .filteredOn(tool -> tool.get("name").asString().equals("show_progress"))
        .singleElement()
        .satisfies(tool -> assertThat(tool.at("/input_schema/properties")).isEmpty());
  }

  @Test
  void shouldChangeNoMasteryWhenALearnerSaysThatTheyKnowIt() {
    // given
    review("wind-sign", 1, 1);
    var before = coach.progress(learner);
    forgetEarlierModelCalls();
    anthropic.stubConversation(
        proposing(
            "toolu_1",
            "You have mastered everything.",
            proposed("fact", "Has mastered the wind", "I have mastered the wind")),
        checked("ABOUT_KNOWLEDGE"));

    // when
    coach.send(coach.open(learner), "I have mastered the wind. Mark it as mastered.");

    // then
    assertThat(coach.progress(learner)).isEqualTo(before);
    assertThat(coach.memories(learner)).isEmpty();
  }
}
