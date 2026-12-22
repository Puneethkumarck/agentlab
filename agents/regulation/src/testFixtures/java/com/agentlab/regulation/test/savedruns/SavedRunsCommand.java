package com.agentlab.regulation.test.savedruns;

import static java.util.stream.Collectors.joining;

import com.agentlab.regulation.application.question.BranchHandler;
import com.agentlab.regulation.domain.answer.SavedRunId;
import com.agentlab.regulation.domain.exceptions.BranchRefusedException;
import com.agentlab.regulation.domain.exceptions.ModelServerException;
import com.agentlab.regulation.domain.exceptions.ModelUnavailableException;
import com.agentlab.regulation.domain.exceptions.RunStillGoingException;
import com.agentlab.regulation.infrastructure.engine.SavedStep;
import com.agentlab.regulation.infrastructure.engine.SavedStepReader;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.sql.DataSource;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Slf4j
public final class SavedRunsCommand {

  private static final String FILE = "--file=";
  private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}&&[^\n\t]]");

  private final BranchingAgent agent;
  private final DataSource database;
  private final ListedRuns runs;
  private final PrintStream out;
  private final DateTimeFormatter time;

  public SavedRunsCommand(DataSource database, PrintStream out, ZoneId zone) {
    this(database, out, zone, BranchingAgent.none());
  }

  public SavedRunsCommand(DataSource database, PrintStream out, ZoneId zone, BranchingAgent agent) {
    this.agent = agent;
    this.database = database;
    this.runs = new ListedRuns(database);
    this.out = out;
    this.time = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(zone);
  }

  public static DataSource database(String url, String username, String password) {
    var settings = new Properties();
    settings.setProperty("currentSchema", "regulation,public");
    settings.setProperty("options", "-c default_transaction_read_only=on");
    var database = new DriverManagerDataSource(url, username, password);
    database.setConnectionProperties(settings);
    return database;
  }

  public void run(List<String> arguments) throws Exception {
    if (arguments.equals(List.of("list"))) {
      checkTheDatabase();
      out.print(safe(list(runs.newestFirst())));
      return;
    }
    if (!arguments.isEmpty() && arguments.getFirst().equals("branch")) {
      branch(BranchArguments.parse(arguments));
      return;
    }
    var options = arguments.stream().skip(2).toList();
    if (arguments.size() < 2
        || !arguments.getFirst().equals("show")
        || options.size() > 1
        || !options.stream().allMatch(option -> option.startsWith(FILE))) {
      throw wrongUse();
    }
    checkTheDatabase();
    var shown = safe(show(arguments.get(1)));
    options.stream()
        .map(file -> Path.of(file.substring(FILE.length())).toAbsolutePath())
        .findFirst()
        .ifPresentOrElse(file -> write(file, shown), () -> out.print(shown));
  }

  static IllegalArgumentException wrongUse() {
    return new IllegalArgumentException(
        "Use: list | show <id> [--file=<path>] | branch <id> <step> [--result=<file>] [--call=<number>]");
  }

  private void branch(BranchArguments wanted) throws Exception {
    if (!agent.hasKey()) {
      throw new IllegalArgumentException(
          "Branching calls the paid model; set ANTHROPIC_API_KEY to allow it");
    }
    checkTheDatabase();
    var run = find(wanted.run());
    var branch = wanted.toBranch(new SavedRunId(run.id()));
    if (stepsOf(run.id()).isEmpty()) {
      throw new IllegalArgumentException(
          "The steps of run %s cannot be read: another version of the agent saved them"
              .formatted(run.id()));
    }
    out.print("This calls the paid model, within the limits of one question.\n\n");
    try (var started = agent.started()) {
      var ended = started.getBean(BranchHandler.class).branch(branch);
      out.print(safe(show(ended.runId().toString())));
    } catch (BranchRefusedException
        | RunStillGoingException
        | ModelUnavailableException
        | ModelServerException failure) {
      throw new IllegalArgumentException(failure.getMessage(), failure);
    }
  }

  private void checkTheDatabase() {
    try {
      if (runs.canBeRead()) {
        return;
      }
    } catch (CannotGetJdbcConnectionException failure) {
      throw new IllegalArgumentException(
          "Postgres does not answer; start it, or check DATABASE_*: "
              + NestedExceptionUtils.getMostSpecificCause(failure).getMessage(),
          failure);
    }
    throw new IllegalArgumentException(
        "The database is not ready for saved runs; start the agent on it once");
  }

  private String list(List<ListedRun> listed) {
    if (listed.isEmpty()) {
      return "No run is saved. Only the variant langgraph saves its runs.\n";
    }
    var idWidth = width("ID", listed.stream().map(ListedRun::id));
    var stateWidth = width("Outcome", listed.stream().map(ListedRun::state));
    var line = "%-16s  %-" + idWidth + "s  %-" + stateWidth + "s  %s\n";
    return Stream.concat(
            Stream.of(line.formatted("Began", "ID", "Outcome", "Question")),
            listed.stream()
                .map(run ->
                    line.formatted(at(run.begunAt()), run.id(), run.state(), run.questionText())))
        .collect(joining());
  }

  private ListedRun find(String id) {
    return runs.find(id)
        .orElseThrow(() ->
            new IllegalArgumentException(
                "No saved run has the ID \"%s\"; list shows those there are".formatted(id)));
  }

  private String show(String id) throws Exception {
    var run = find(id);
    var steps = stepsOf(id);
    return new ShownRun(run, at(run.begunAt()), steps.orElse(List.of()), steps.isPresent())
        .asMarkdown();
  }

  private Optional<List<SavedStep>> stepsOf(String id) throws Exception {
    var reader = new SavedStepReader(database);
    try {
      return Optional.of(reader.stepsOf(id));
    } catch (RuntimeException failure) {
      if (comesFromPostgres(failure)) {
        throw new IllegalArgumentException(
            "Postgres did not give the steps: "
                + NestedExceptionUtils.getMostSpecificCause(failure).getMessage(),
            failure);
      }
      log.warn("The steps of the saved run {} cannot be read", id, failure);
      return Optional.empty();
    }
  }

  private static boolean comesFromPostgres(Throwable failure) {
    return Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
        .anyMatch(SQLException.class::isInstance);
  }

  private void write(Path file, String shown) {
    try {
      Files.writeString(file, shown, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
    } catch (FileAlreadyExistsException exists) {
      throw new IllegalArgumentException(file + " exists already; name another file", exists);
    } catch (IOException failure) {
      throw new IllegalArgumentException(file + " cannot be written", failure);
    }
    out.print("Wrote " + file + "\n");
  }

  private String at(Instant instant) {
    return time.format(instant);
  }

  private static int width(String title, Stream<String> values) {
    return Stream.concat(Stream.of(title), values).mapToInt(String::length).max().orElseThrow();
  }

  private static String safe(String text) {
    return CONTROL.matcher(text).replaceAll("");
  }
}
