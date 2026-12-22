package com.agentlab.regulation.infrastructure.db.corpus;

import static com.agentlab.regulation.infrastructure.db.corpus.CorpusRepositoryAdapter.SCHEMA;
import static java.util.stream.Collectors.groupingBy;
import static lombok.AccessLevel.PRIVATE;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.table;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.InsertSetMoreStep;
import org.jooq.Query;
import org.jooq.Record;
import org.jooq.Table;

@NoArgsConstructor(access = PRIVATE)
final class StructureRows {

  private static final Table<Record> DIVISIONS = table(name(SCHEMA, "division"));
  private static final Table<Record> DIVISION_ARTICLES = table(name(SCHEMA, "division_article"));
  private static final Table<Record> REFERENCES = table(name(SCHEMA, "reference"));
  private static final Table<Record> TERMS = table(name(SCHEMA, "defined_term"));
  private static final Field<String> ADDRESS = field(name("address"), String.class);
  private static final Field<String> ACT = field(name("act"), String.class);
  private static final Field<Integer> POSITION = field(name("position"), Integer.class);
  private static final Field<String> NAME = field(name("name"), String.class);
  private static final Field<String> HEADING = field(name("heading"), String.class);
  private static final Field<String> DIVISION = field(name("division"), String.class);
  private static final Field<String> ARTICLE = field(name("article"), String.class);
  private static final Field<String> PROVISION = field(name("provision"), String.class);
  private static final Field<Integer> STARTS_AT = field(name("starts_at"), Integer.class);
  private static final Field<String> TEXT = field(name("text"), String.class);
  private static final Field<String> OUTCOME = field(name("outcome"), String.class);
  private static final Field<String> TO_PROVISION = field(name("to_provision"), String.class);
  private static final Field<String> TO_DIVISION = field(name("to_division"), String.class);
  private static final Field<String> OUTSIDE_ACT = field(name("outside_act"), String.class);
  private static final Field<String> PLACE = field(name("place"), String.class);
  private static final Field<String> TERM = field(name("term"), String.class);

  static void insertAll(DSLContext transaction, List<Act> acts) {
    transaction.batch(ofEach(acts, act -> divisions(transaction, act))).execute();
    transaction.batch(ofEach(acts, act -> terms(transaction, act))).execute();
    transaction.batch(ofEach(acts, act -> references(transaction, act))).execute();
  }

  private static List<Query> ofEach(List<Act> acts, Function<Act, Stream<Query>> rows) {
    return acts.stream().flatMap(rows).toList();
  }

  private static Stream<Query> divisions(DSLContext transaction, Act act) {
    var divisions = act.structure().divisions();
    return IntStream.range(0, divisions.size())
        .boxed()
        .flatMap(position -> division(transaction, position, divisions.get(position)));
  }

  private static Stream<Query> division(DSLContext transaction, int position, Division division) {
    var address = addressOf(division.act(), division.name());
    Query row =
        transaction
            .insertInto(DIVISIONS)
            .set(ADDRESS, address)
            .set(ACT, division.act())
            .set(POSITION, position)
            .set(NAME, division.name())
            .set(HEADING, division.heading());
    var articles =
        division.articles().stream()
            .map(article ->
                transaction
                    .insertInto(DIVISION_ARTICLES)
                    .set(DIVISION, address)
                    .set(ARTICLE, ProvisionAddress.ofArticle(division.act(), article).toString()));
    return Stream.concat(Stream.of(row), articles);
  }

  private static Stream<Query> terms(DSLContext transaction, Act act) {
    return act.structure().terms().stream().map(term -> term(transaction, term));
  }

  private static Query term(DSLContext transaction, DefinedTerm term) {
    return transaction
        .insertInto(TERMS)
        .set(ACT, term.definition().act())
        .set(TERM, term.term())
        .set(PROVISION, term.definition().toString());
  }

  private static Stream<Query> references(DSLContext transaction, Act act) {
    return act.structure().references().stream()
        .collect(groupingBy(Reference::from))
        .values()
        .stream()
        .flatMap(ofOne ->
            IntStream.range(0, ofOne.size())
                .mapToObj(position -> reference(transaction, position, ofOne.get(position))));
  }

  private static Query reference(DSLContext transaction, int position, Reference reference) {
    var row =
        transaction
            .insertInto(REFERENCES)
            .set(PROVISION, reference.from().toString())
            .set(POSITION, position)
            .set(STARTS_AT, reference.position())
            .set(TEXT, reference.text());
    return withTarget(row, reference);
  }

  private static Query withTarget(InsertSetMoreStep<Record> row, Reference reference) {
    return switch (reference.target()) {
      case ToProvision(var address) ->
          row.set(OUTCOME, "PROVISION").set(TO_PROVISION, address.toString());
      case ToDivision(var act, var name) ->
          row.set(OUTCOME, "DIVISION").set(TO_DIVISION, addressOf(act, name));
      case ToOutsideAct(var act, var place) ->
          row.set(OUTCOME, "OUTSIDE_ACT").set(OUTSIDE_ACT, act).set(PLACE, place);
      case ToAnnex(var annex) -> row.set(OUTCOME, "ANNEX").set(PLACE, annex);
      case NotUnderstood() -> row.set(OUTCOME, "NOT_UNDERSTOOD");
    };
  }

  private static String addressOf(String act, String division) {
    return act + ":" + division;
  }
}
