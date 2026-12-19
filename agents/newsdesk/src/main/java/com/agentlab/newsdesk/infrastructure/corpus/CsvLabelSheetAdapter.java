package com.agentlab.newsdesk.infrastructure.corpus;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Comparator.comparingLong;

import com.agentlab.newsdesk.application.config.CorpusProperties;
import com.agentlab.newsdesk.domain.exceptions.LabelSheetUnreadableException;
import com.agentlab.newsdesk.domain.label.LabelPass;
import com.agentlab.newsdesk.domain.label.LabelRow;
import com.agentlab.newsdesk.domain.label.LabelSheet;
import com.agentlab.newsdesk.domain.label.LabelSheetRepository;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.dataformat.csv.CsvMapper;
import tools.jackson.dataformat.csv.CsvReadFeature;
import tools.jackson.dataformat.csv.CsvSchema;
import tools.jackson.dataformat.csv.CsvWriteFeature;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CsvLabelSheetAdapter implements LabelSheetRepository {

  private static final String LINK = "link";
  private static final String IN_SCOPE = "in scope";
  private static final String CATEGORY = "category";
  private static final List<String> COLUMNS =
      List.of("number", "feed", "title", "teaser", LINK, IN_SCOPE, CATEGORY);
  private static final Set<String> READ = new TreeSet<>(List.of(LINK, IN_SCOPE, CATEGORY));
  private static final String BYTE_ORDER_MARK = "\uFEFF";
  private static final String QUOTED = "\"[^\"]*\"";
  private static final String FORMULA_STARTS = "=+-@";
  private static final List<Character> DELIMITERS = List.of(',', ';', '\t');
  private static final CsvMapper CSV =
      CsvMapper.builder()
          .enable(CsvReadFeature.WRAP_AS_ARRAY)
          .enable(CsvWriteFeature.ALWAYS_QUOTE_STRINGS)
          .build();

  private final CorpusProperties properties;

  @Override
  public Optional<LabelSheet> find(LocalDate date, LabelPass pass) {
    var file = file(date, pass);
    if (Files.notExists(file)) {
      return Optional.empty();
    }
    try {
      var text = new String(Files.readAllBytes(file), UTF_8);
      return Optional.of(sheet(file, cells(text.replaceFirst("^" + BYTE_ORDER_MARK, ""))));
    } catch (IOException failure) {
      throw LabelSheetUnreadableException.at(file, failure.toString(), failure);
    } catch (JacksonException failure) {
      throw LabelSheetUnreadableException.at(file, reason(failure), failure);
    }
  }

  @Override
  public Path writeBlank(NewsDay day, LabelPass pass) {
    var file = file(day.date(), pass);
    var rows =
        Stream.concat(Stream.of(COLUMNS), day.items().stream().map(CsvLabelSheetAdapter::cells))
            .toList();
    try {
      Files.createDirectories(file.getParent());
      return Files.writeString(
          file, BYTE_ORDER_MARK + CSV.writer(CsvSchema.emptySchema()).writeValueAsString(rows));
    } catch (IOException failure) {
      throw LabelSheetUnreadableException.at(file, failure.toString(), failure);
    } catch (JacksonException failure) {
      throw LabelSheetUnreadableException.at(file, reason(failure), failure);
    }
  }

  private Path file(LocalDate date, LabelPass pass) {
    var name =
        switch (pass) {
          case FIRST -> date + ".csv";
          case SECOND -> date + ".second.csv";
        };
    return properties.directory().resolve("labels").resolve(name);
  }

  private static List<String> cells(FeedItem item) {
    return List.of(
        Integer.toString(item.number()),
        item.feed(),
        asText(item.title()),
        asText(item.teaser()),
        item.link().value(),
        "",
        "");
  }

  private static String asText(String text) {
    var start = text.stripLeading();
    return !start.isEmpty() && FORMULA_STARTS.indexOf(start.charAt(0)) >= 0 ? "'" + text : text;
  }

  private static List<String[]> cells(String text) {
    var schema = CsvSchema.emptySchema().withColumnSeparator(delimiter(text));
    try (var rows = CSV.readerFor(String[].class).with(schema).<String[]>readValues(text)) {
      return rows.readAll();
    }
  }

  private static String reason(JacksonException failure) {
    var location = failure.getLocation();
    return location == null
        ? failure.getOriginalMessage()
        : "line %d: %s".formatted(location.getLineNr(), failure.getOriginalMessage());
  }

  private static char delimiter(String text) {
    var header = text.lines().findFirst().orElse("").replaceAll(QUOTED, "");
    return DELIMITERS.stream()
        .max(comparingLong(delimiter -> header.chars().filter(next -> next == delimiter).count()))
        .orElseThrow();
  }

  private static LabelSheet sheet(Path file, List<String[]> cells) {
    var header =
        cells.isEmpty()
            ? List.<String>of()
            : Arrays.stream(cells.getFirst())
                .map(name -> name.strip().toLowerCase(Locale.ROOT))
                .toList();
    if (!header.containsAll(READ)) {
      throw LabelSheetUnreadableException.withoutColumns(file, READ);
    }
    return new LabelSheet(
        IntStream.range(1, cells.size())
            .mapToObj(cells::get)
            .filter(row -> Arrays.stream(row).anyMatch(cell -> !cell.isBlank()))
            .map(row ->
                new LabelRow(
                    cell(row, header.indexOf(LINK)),
                    cell(row, header.indexOf(IN_SCOPE)),
                    cell(row, header.indexOf(CATEGORY))))
            .toList());
  }

  private static String cell(String[] row, int column) {
    return column < row.length ? row[column] : "";
  }
}
