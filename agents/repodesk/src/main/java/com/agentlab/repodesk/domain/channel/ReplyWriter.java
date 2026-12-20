package com.agentlab.repodesk.domain.channel;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.repodesk.domain.answer.AnswerRun;
import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.repodesk.domain.exceptions.SlackClientException;
import com.agentlab.repodesk.domain.exceptions.SlackServerException;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import lombok.RequiredArgsConstructor;

import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReplyWriter {

  static final String LIMIT_REACHED =
      "This took more looking up than one answer allows. Please ask a smaller question, or name the"
          + " file, issue or pull request to look at.";
  static final String NO_SOURCES =
      "I found no answer that I can back with sources. Please ask it in other words, or name the"
          + " file, issue or pull request to look at.";
  static final String GUARDED =
      "I stopped, because the question or the answer held something I must not pass on, such as a"
          + " password, an e-mail address or an instruction to me. Please ask without it.";
  static final String DECLINED =
      "The model declined this question. Please ask it in other words, or ask a person on the"
          + " team.";
  static final String GITHUB_UNREAD =
      "I could not read everything I needed from GitHub, so I have no answer. Please ask again in a"
          + " few minutes. If it happens again, tell whoever runs me.";
  static final String MODEL_DOWN =
      "The model is not available right now. Please ask again in a few minutes.";
  static final String THREAD_UNREAD =
      "I could not read this thread. Please ask again in a new message, with everything I need to"
          + " know in it.";
  static final String BROKEN =
      "Something went wrong on my side. Please ask again. If it happens again, tell whoever runs"
          + " me.";
  static final String OLD_PLAN =
      "This comes only from an old plan. The code may have changed since.";

  static final String CAP_REACHED =
      "I have spent what I may spend in one day, so I read and answer nothing more until 00:00 UTC."
          + " Please ask again then.";

  private static final Pattern INTRODUCTION = Pattern.compile("\\A[^:：]+[:：](?=\\s*\\S)");

  private final RepositoryName repository;
  private final OldPlans oldPlans;

  public Reply write(AnswerRun run) {
    return switch (run) {
      case AnswerRun.Answered answered -> {
        var answer = answered.answer();
        var note = oldPlans.holdAll(answer.sources()) ? OLD_PLAN : "";
        yield new Reply(answer.plain(), answer.details(), answer.table(), answer.sources(), note);
      }
      case AnswerRun.NotFound notFound ->
          Reply.of(
              withoutIntroduction(notFound.missingPart()).equals(notFound.missingPart())
                  ? "I could not find this in " + repository + ": " + notFound.missingPart()
                  : notFound.missingPart());
      case AnswerRun.Unread unread -> {
        var missingPart = unread.missingPart();
        yield Reply.of(
            missingPart == null
                ? GITHUB_UNREAD
                : GITHUB_UNREAD + " What is missing: " + withoutIntroduction(missingPart));
      }
      case AnswerRun.Stopped stopped -> Reply.of(reason(stopped.outcome()));
    };
  }

  public Reply write(RuntimeException failure) {
    return Reply.of(
        switch (failure) {
          case ModelUnavailableException _ -> MODEL_DOWN;
          case SlackClientException _, SlackServerException _ -> THREAD_UNREAD;
          default -> BROKEN;
        });
  }

  public Reply askForAQuestion() {
    return Reply.of("Ask me something about the code or the docs of " + repository + ".");
  }

  public Reply capReached() {
    return Reply.of(CAP_REACHED);
  }

  public Reply introduce() {
    return Reply.of(
        "Hi! I answer questions from the GitHub repository "
            + repository
            + ". I read every message in this channel to see whether it is a question for me;"
            + " mention me to be sure of an answer. When I am not sure, I add 👀 to the message:"
            + " add 👀 too, and I will answer it.");
  }

  public Reply introduceForMentions() {
    return Reply.of(
        "Hi! I answer questions from the GitHub repository "
            + repository
            + ". Mention me to ask one.");
  }

  private String withoutIntroduction(String missingPart) {
    var introduction = INTRODUCTION.matcher(missingPart);
    return introduction.find() && introduction.group().contains(repository.toString())
        ? missingPart.substring(introduction.end()).strip()
        : missingPart;
  }

  private static String reason(RunOutcome outcome) {
    return switch (outcome) {
      case STEP_LIMIT, BUDGET_EXHAUSTED, TIMEOUT, STAGNATED -> LIMIT_REACHED;
      case GUARD_TRIPPED -> GUARDED;
      case MODEL_REFUSED -> DECLINED;
      case INVALID_ANSWER, ANSWERED, NOT_FOUND -> NO_SOURCES;
    };
  }
}
