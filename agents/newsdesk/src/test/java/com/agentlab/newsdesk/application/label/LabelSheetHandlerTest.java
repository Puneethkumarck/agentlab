package com.agentlab.newsdesk.application.label;

import static com.agentlab.newsdesk.test.fixtures.FixtureDays.NOT_READY_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.PARTIAL_DAY;
import static com.agentlab.newsdesk.test.fixtures.FixtureDays.TOO_MANY_GAPS_DAY;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.DATE;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.dayOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.gapsOf;
import static com.agentlab.newsdesk.test.fixtures.LabelFixtures.sheet;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.newsdesk.domain.exceptions.LabelSheetRefusedException;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelSheet;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LabelSheetHandlerTest {

  private static final NewsDay DAY = dayOf(1);
  private static final NewsDayState COMPLETE = new NewsDayState.Complete(DAY);
  private static final Path WRITTEN = Path.of("written.csv");

  @Mock private NewsDayProvider newsDays;
  @Mock private LabelSheetRepository sheets;
  @InjectMocks private LabelSheetHandler handler;

  static Stream<Arguments> daysWithoutASheet() {
    return Stream.of(
        arguments(new NewsDayState.NotCaptured(DATE), "The news day 2026-02-10 was not captured"),
        arguments(
            PARTIAL_DAY,
            "The news day 2026-02-10 is not complete: authority MISSED_BETWEEN_CAPTURES,"
                + " tollgate MISSED_BETWEEN_CAPTURES"),
        arguments(
            NOT_READY_DAY, "The news day 2026-02-10 is not complete: " + gapsOf(NOT_READY_DAY)),
        arguments(
            TOO_MANY_GAPS_DAY,
            "The news day 2026-02-10 is not complete: " + gapsOf(TOO_MANY_GAPS_DAY)));
  }

  static Stream<Arguments> secondSheetRefusals() {
    return Stream.of(
        arguments(Optional.empty(), "A second sheet of 2026-02-10 needs a first one with labels"),
        arguments(
            Optional.of(sheet("")), "A second sheet of 2026-02-10 needs a first one with labels"));
  }

  @ParameterizedTest
  @MethodSource("daysWithoutASheet")
  void shouldRefuseADayThatIsNotCompleteNamingItsGaps(NewsDayState state, String message) {
    // given
    given(newsDays.newsDay(DATE)).willReturn(state);

    // when/then
    assertThatThrownBy(() -> handler.write(DATE, LabelPass.FIRST))
        .isInstanceOf(LabelSheetRefusedException.class)
        .hasMessage(message);
    then(sheets).shouldHaveNoInteractions();
  }

  @Test
  void shouldWriteAgainOverASheetWithoutLabels() {
    // given
    given(newsDays.newsDay(DATE)).willReturn(COMPLETE);
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(Optional.of(sheet("")));
    given(sheets.writeBlank(DAY, LabelPass.FIRST)).willReturn(WRITTEN);

    // when
    var written = handler.write(DATE, LabelPass.FIRST);

    // then
    assertThat(written).isEqualTo(WRITTEN);
  }

  @Test
  void shouldNeverOverwriteLabels() {
    // given
    given(newsDays.newsDay(DATE)).willReturn(COMPLETE);
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(Optional.of(sheet("n")));

    // when/then
    assertThatThrownBy(() -> handler.write(DATE, LabelPass.FIRST))
        .isInstanceOf(LabelSheetRefusedException.class)
        .hasMessage("The sheet of 2026-02-10 has labels and is never overwritten");
    then(sheets).should().find(DATE, LabelPass.FIRST);
    then(sheets).shouldHaveNoMoreInteractions();
  }

  @ParameterizedTest
  @MethodSource("secondSheetRefusals")
  void shouldRefuseASecondSheetWithoutFirstLabels(Optional<LabelSheet> first, String message) {
    // given
    given(newsDays.newsDay(DATE)).willReturn(COMPLETE);
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(first);

    // when/then
    assertThatThrownBy(() -> handler.write(DATE, LabelPass.SECOND))
        .isInstanceOf(LabelSheetRefusedException.class)
        .hasMessage(message);
  }

  @Test
  void shouldRefuseToCheckASheetThatDoesNotExist() {
    // given
    given(sheets.find(DATE, LabelPass.FIRST)).willReturn(Optional.empty());

    // when/then
    assertThatThrownBy(() -> handler.check(DATE, LabelPass.FIRST))
        .isInstanceOf(LabelSheetRefusedException.class)
        .hasMessage("There is no such sheet of 2026-02-10; write it first");
  }
}
