package com.agentlab.regulation.infrastructure.db.corpus;

import static java.util.stream.Collectors.joining;
import static org.jooq.impl.DSL.count;
import static org.jooq.impl.DSL.currentOffsetDateTime;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchableAct;

import lombok.RequiredArgsConstructor;

import java.net.URI;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Query;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CorpusRepositoryAdapter implements CorpusRepository {

  static final String SCHEMA = "regulation";
  private static final long STORING = 0x4147_4c5f_5245_4700L;

  private static final Table<Record> CORPUS = table(name(SCHEMA, "corpus"));
  private static final Field<String> HASH = field(name("hash"), String.class);
  private static final Field<OffsetDateTime> STORED_AT =
      field(name("stored_at"), OffsetDateTime.class);

  private static final Table<Record> ACTS = table(name(SCHEMA, "act"));
  private static final Field<String> KEY = field(name("key"), String.class);
  private static final Field<Integer> POSITION = field(name("position"), Integer.class);
  private static final Field<String> SHORT_NAME = field(name("short_name"), String.class);
  private static final Field<String> TITLE = field(name("title"), String.class);
  private static final Field<String> IDENTIFIER = field(name("identifier"), String.class);
  private static final Field<LocalDate> VERSION = field(name("version"), LocalDate.class);
  private static final Field<String> ORIGIN = field(name("origin"), String.class);
  private static final Field<String> LICENCE = field(name("licence"), String.class);
  private static final Field<String> JURISDICTION = field(name("jurisdiction"), String.class);
  private static final Field<String> NOTICE = field(name("notice"), String.class);
  private static final Field<String[]> MISSING_AMENDMENTS =
      field(name("missing_amendments"), String[].class);
  private static final Field<String> FORMAT = field(name("format"), String.class);

  private static final Table<Record> PROVISIONS = table(name(SCHEMA, "provision"));
  private static final Field<String> ADDRESS = field(name("address"), String.class);
  private static final Field<String> ACT = field(name("act"), String.class);
  private static final Field<String> PARENT = field(name("parent"), String.class);
  private static final Field<String> KIND = field(name("kind"), String.class);
  private static final Field<String> ARTICLE_TITLE = field(name("article_title"), String.class);
  private static final Field<String> TEXT = field(name("text"), String.class);
  private static final Field<String> OPENING = field(name("opening"), String.class);
  private static final Field<String> SEARCH_TEXT = field(name("search_text"), String.class);
  private static final Field<String> EMBEDDINGS = field(name("embeddings"), String.class);
  private static final Field<Integer> HELD = field(name("held"), Integer.class);

  private final DSLContext database;

  @Override
  public boolean replaceUnlessStored(String hash, Supplier<List<SearchableAct>> acts) {
    return database.transactionResult(configuration -> {
      var transaction = configuration.dsl();
      transaction.execute("SELECT pg_advisory_xact_lock(?)", STORING);
      if (transaction.fetchExists(CORPUS, HASH.eq(hash))) {
        return false;
      }
      replace(transaction, hash, acts.get());
      return true;
    });
  }

  @Override
  public String hash() {
    return database.select(HASH).from(CORPUS).fetchSingle(HASH);
  }

  @Override
  public List<HeldAct> heldActs() {
    var held =
        database
            .select(count())
            .from(PROVISIONS)
            .where(ACT.eq(KEY))
            .<Integer>asField(HELD.getName());
    return database
        .select(
            KEY,
            SHORT_NAME,
            TITLE,
            IDENTIFIER,
            VERSION,
            ORIGIN,
            LICENCE,
            JURISDICTION,
            NOTICE,
            MISSING_AMENDMENTS,
            FORMAT,
            held)
        .from(ACTS)
        .orderBy(POSITION)
        .fetch(row -> new HeldAct(details(row), row.get(held)));
  }

  @Override
  public List<HeldProvision> withAllBelow(ProvisionAddress address) {
    return provisions(ADDRESS.eq(address.toString()).or(ADDRESS.startsWith(address + "(")));
  }

  @Override
  public List<HeldProvision> above(ProvisionAddress address) {
    var above =
        Stream.iterate(
                address.parent(),
                Optional::isPresent,
                below -> below.flatMap(ProvisionAddress::parent))
            .flatMap(Optional::stream)
            .map(ProvisionAddress::toString)
            .toList();
    return provisions(ADDRESS.in(above));
  }

  private List<HeldProvision> provisions(Condition which) {
    return database
        .select(ADDRESS, ARTICLE_TITLE, TEXT, OPENING)
        .from(PROVISIONS)
        .where(which)
        .orderBy(POSITION)
        .fetch(row ->
            HeldProvision.builder()
                .address(ProvisionAddress.parse(row.get(ADDRESS)))
                .articleTitle(row.get(ARTICLE_TITLE))
                .text(row.get(TEXT))
                .opening(row.get(OPENING))
                .build());
  }

  private static void replace(DSLContext transaction, String hash, List<SearchableAct> acts) {
    transaction.deleteFrom(CORPUS).execute();
    transaction.deleteFrom(ACTS).execute();
    IntStream.range(0, acts.size())
        .forEach(position -> insert(transaction, position, acts.get(position)));
    StructureRows.insertAll(transaction, acts.stream().map(SearchableAct::act).toList());
    transaction
        .insertInto(CORPUS)
        .set(HASH, hash)
        .set(STORED_AT, currentOffsetDateTime())
        .execute();
  }

  private static void insert(DSLContext transaction, int position, SearchableAct searchable) {
    var act = searchable.act();
    var details = act.details();
    transaction
        .insertInto(ACTS)
        .set(KEY, details.key())
        .set(POSITION, position)
        .set(SHORT_NAME, details.shortName())
        .set(TITLE, details.title())
        .set(IDENTIFIER, details.identifier())
        .set(VERSION, details.version())
        .set(ORIGIN, details.origin().toString())
        .set(LICENCE, details.licence())
        .set(JURISDICTION, details.jurisdiction())
        .set(NOTICE, details.notice())
        .set(MISSING_AMENDMENTS, details.missingAmendments().toArray(String[]::new))
        .set(FORMAT, details.format().name())
        .execute();
    var provisions = act.provisions();
    transaction
        .batch(
            IntStream.range(0, provisions.size())
                .mapToObj(index ->
                    insertion(transaction, index, provisions.get(index), searchable.entries()))
                .toList())
        .execute();
  }

  private static Query insertion(
      DSLContext transaction,
      int position,
      Provision provision,
      Map<ProvisionAddress, SearchEntry> entries) {
    var entry = Optional.ofNullable(entries.get(provision.address()));
    return transaction
        .insertInto(PROVISIONS)
        .set(ADDRESS, provision.address().toString())
        .set(ACT, provision.address().act())
        .set(POSITION, position)
        .set(PARENT, provision.address().parent().map(ProvisionAddress::toString).orElse(null))
        .set(KIND, provision.kind().name())
        .set(ARTICLE_TITLE, provision.articleTitle())
        .set(TEXT, provision.text())
        .set(OPENING, provision.opening())
        .set(SEARCH_TEXT, entry.map(SearchEntry::text).orElse(null))
        .set(
            EMBEDDINGS,
            field(
                "CAST(? AS public.vector[])",
                String.class,
                entry.map(CorpusRepositoryAdapter::vectorsOf).orElse(null)));
  }

  private static String vectorsOf(SearchEntry entry) {
    return entry.embeddings().stream()
        .map(embedding -> "\"%s\"".formatted(embedding.values()))
        .collect(joining(",", "{", "}"));
  }

  private static ActDetails details(Record row) {
    return ActDetails.builder()
        .key(row.get(KEY))
        .shortName(row.get(SHORT_NAME))
        .title(row.get(TITLE))
        .identifier(row.get(IDENTIFIER))
        .version(row.get(VERSION))
        .origin(URI.create(row.get(ORIGIN)))
        .licence(row.get(LICENCE))
        .jurisdiction(row.get(JURISDICTION))
        .notice(row.get(NOTICE))
        .missingAmendments(List.of(row.get(MISSING_AMENDMENTS)))
        .format(ActFormat.valueOf(row.get(FORMAT)))
        .build();
  }
}
