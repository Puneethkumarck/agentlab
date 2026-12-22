package com.agentlab.regulation.test.savedruns;

import static java.util.stream.Collectors.joining;

import com.agentlab.regulation.infrastructure.engine.SavedStep;
import com.agentlab.regulation.infrastructure.engine.SavedStepReader;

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
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.sql.DataSource;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public final class SavedRunsCommand {

  private static final String FILE = "--file=";
  private static final Pattern CONTROL = Pattern.compile("[\\p{Cc}&&[^\n\t]]");
  private static final Pattern SPACE = Pattern.compile("\\s+");

  private final DataSource database;
  private final ListedRuns runs;
  private final PrintStream out;
  private final DateTimeFormatter time;

  public SavedRunsCommand(DataSource database, PrintStream out, ZoneId zone) {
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

  public void run(List<String> arguments) {
    if (arguments.equals(List.of("list"))) {
      checkTheDatabase();
      out.print(safe(list(runs.newestFirst())));
      return;
    }
    var files = arguments.stream().filter(argument -> argument.startsWith(FILE)).toList();
    var words = arguments.stream().filter(argument -> !argument.startsWith("--")).toList();
    if (words.size() != 2
        || !words.getFirst().equals("show")
        || files.size() > 1
        || words.size() + files.size() != arguments.size()) {
      throw new IllegalArgumentException("Use: list | show <id> [--file=<path>]");
    }
    checkTheDatabase();
    var shown = safe(show(words.getLast()));
    files.stream()
        .map(file -> Path.of(file.substring(FILE.length())).toAbsolutePath())
        .findFirst()
        .ifPresentOrElse(file -> write(file, shown), () -> out.print(shown));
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
                    line.formatted(
                        at(run.begunAt()),
                        run.id(),
                        run.state(),
                        SPACE.matcher(run.questionText()).replaceAll(" "))))
        .collect(joining());
  }

  private String show(String id) {
    var run =
        runs.find(id)
            .orElseThrow(() ->
                new IllegalArgumentException(
                    "No saved run has the ID \"%s\"; list shows those there are".formatted(id)));
    var steps = stepsOf(id);
    return new ShownRun(run, at(run.begunAt()), steps.orElse(List.of()), steps.isPresent())
        .asMarkdown();
  }

  private Optional<List<SavedStep>> stepsOf(String id) {
    try {
      return Optional.of(new SavedStepReader(database).stepsOf(id));
    } catch (Exception failure) {
      if (NestedExceptionUtils.getMostSpecificCause(failure) instanceof SQLException) {
        throw new IllegalStateException("The steps could not be fetched", failure);
      }
      return Optional.empty();
    }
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
