package com.agentlab.newsdesk.application.label;

import com.agentlab.newsdesk.domain.exceptions.LabelSheetRefusedException;
import com.agentlab.newsdesk.domain.label.LabelComparison;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelSheet;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.newsdesk.domain.newsday.NewsDayProvider;
import com.agentlab.newsdesk.domain.newsday.NewsDayState;

import lombok.RequiredArgsConstructor;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LabelSheetHandler {

  private final NewsDayProvider newsDays;
  private final LabelSheetRepository sheets;

  public Path write(LocalDate date, LabelPass pass) {
    var day = completeDay(date);
    if (pass == LabelPass.SECOND && !hasLabels(date, LabelPass.FIRST)) {
      throw LabelSheetRefusedException.firstNotLabelled(date);
    }
    if (hasLabels(date, pass)) {
      throw LabelSheetRefusedException.alreadyLabelled(date);
    }
    return sheets.writeBlank(day, pass);
  }

  public List<String> check(LocalDate date, LabelPass pass) {
    return sheet(date, pass).problems(completeDay(date));
  }

  public LabelComparison compare(LocalDate date) {
    var day = completeDay(date);
    var first = sheet(date, LabelPass.FIRST);
    var second = sheet(date, LabelPass.SECOND);
    var problems =
        Stream.concat(
                first.problems(day).stream().map("first sheet: %s"::formatted),
                second.problems(day).stream().map("second sheet: %s"::formatted))
            .toList();
    if (!problems.isEmpty()) {
      throw LabelSheetRefusedException.withProblems(problems);
    }
    return LabelComparison.of(day, first.labels(), second.labels());
  }

  private boolean hasLabels(LocalDate date, LabelPass pass) {
    return sheets.find(date, pass).filter(LabelSheet::hasLabels).isPresent();
  }

  private LabelSheet sheet(LocalDate date, LabelPass pass) {
    return sheets.find(date, pass).orElseThrow(() -> LabelSheetRefusedException.noSheet(date));
  }

  private NewsDay completeDay(LocalDate date) {
    return switch (newsDays.newsDay(date)) {
      case NewsDayState.Complete complete -> complete.day();
      case NewsDayState.NotCaptured notCaptured ->
          throw LabelSheetRefusedException.notCaptured(notCaptured.date());
      case NewsDayState.NotReady notReady ->
          throw LabelSheetRefusedException.notComplete(date, notReady.gaps());
      case NewsDayState.Partial partial ->
          throw LabelSheetRefusedException.notComplete(date, partial.gaps());
      case NewsDayState.TooManyGaps tooMany ->
          throw LabelSheetRefusedException.notComplete(date, tooMany.gaps());
    };
  }
}
