package com.agentlab.regulation.infrastructure.db.corpus;

import static com.agentlab.regulation.infrastructure.db.corpus.CorpusRepositoryAdapter.SCHEMA;
import static org.jooq.impl.DSL.field;
import static org.jooq.impl.DSL.name;
import static org.jooq.impl.DSL.select;
import static org.jooq.impl.DSL.table;

import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.LawStructure;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class LawStructureAdapter implements LawStructure {

  private static final Table<Record> REFERENCES = table(name(SCHEMA, "reference"));
  private static final Table<Record> PROVISIONS = table(name(SCHEMA, "provision"));
  private static final Table<Record> ACTS = table(name(SCHEMA, "act"));
  private static final Table<Record> DIVISIONS = table(name(SCHEMA, "division"));
  private static final Table<Record> DIVISION_ARTICLES = table(name(SCHEMA, "division_article"));
  private static final Table<Record> TERMS = table(name(SCHEMA, "defined_term"));

  private static final Field<String> FROM = text("reference", "provision");
  private static final Field<Integer> PLACE_IN_PROVISION = number("reference", "position");
  private static final Field<Integer> STARTS_AT = number("reference", "starts_at");
  private static final Field<String> WORDS = text("reference", "text");
  private static final Field<String> OUTCOME = text("reference", "outcome");
  private static final Field<String> TO_PROVISION = text("reference", "to_provision");
  private static final Field<String> TO_DIVISION = text("reference", "to_division");
  private static final Field<String> OUTSIDE_ACT = text("reference", "outside_act");
  private static final Field<String> PLACE = text("reference", "place");

  private static final Field<String> ADDRESS = text("provision", "address");
  private static final Field<String> PROVISION_ACT = text("provision", "act");
  private static final Field<Integer> PLACE_IN_ACT = number("provision", "position");
  private static final Field<String> ACT_KEY = text("act", "key");
  private static final Field<Integer> PLACE_OF_ACT = number("act", "position");

  private static final Field<String> DIVISION_ADDRESS = text("division", "address");
  private static final Field<String> DIVISION_ACT = text("division", "act");
  private static final Field<String> DIVISION_NAME = text("division", "name");
  private static final Field<String> HEADING = text("division", "heading");
  private static final Field<String> DIVISION_OF_ARTICLE = text("division_article", "division");
  private static final Field<String> ARTICLE = text("division_article", "article");

  private static final Field<String> TERM = text("defined_term", "term");
  private static final Field<String> DEFINITION = text("defined_term", "provision");

  private final DSLContext database;

  @Override
  public List<Reference> outOf(ProvisionAddress provision) {
    return references(isOrIsInside(FROM, provision));
  }

  @Override
  public List<Reference> into(ProvisionAddress provision) {
    var above =
        Stream.iterate(
                provision.parent(),
                Optional::isPresent,
                below -> below.flatMap(ProvisionAddress::parent))
            .flatMap(Optional::stream)
            .map(ProvisionAddress::toString)
            .toList();
    var article = ProvisionAddress.ofArticle(provision.act(), provision.article()).toString();
    return references(
        isOrIsInside(TO_PROVISION, provision)
            .or(TO_PROVISION.in(above))
            .or(
                TO_DIVISION.in(
                    select(DIVISION_OF_ARTICLE)
                        .from(DIVISION_ARTICLES)
                        .where(ARTICLE.eq(article)))));
  }

  @Override
  public Optional<Division> division(String act, String name) {
    var articles =
        database
            .select(ARTICLE)
            .from(DIVISION_ARTICLES)
            .join(DIVISIONS)
            .on(DIVISION_ADDRESS.eq(DIVISION_OF_ARTICLE))
            .join(PROVISIONS)
            .on(ADDRESS.eq(ARTICLE))
            .where(DIVISION_ACT.eq(act), DIVISION_NAME.eq(name))
            .orderBy(PLACE_IN_ACT)
            .fetch(row -> ProvisionAddress.parse(row.get(ARTICLE)).article());
    return database
        .select(HEADING)
        .from(DIVISIONS)
        .where(DIVISION_ACT.eq(act), DIVISION_NAME.eq(name))
        .fetchOptional(row -> new Division(act, name, row.get(HEADING), articles));
  }

  @Override
  public List<DefinedTerm> terms() {
    return database
        .select(TERM, DEFINITION)
        .from(TERMS)
        .join(PROVISIONS)
        .on(ADDRESS.eq(DEFINITION))
        .join(ACTS)
        .on(ACT_KEY.eq(PROVISION_ACT))
        .orderBy(PLACE_OF_ACT, PLACE_IN_ACT, TERM)
        .fetch(row -> new DefinedTerm(row.get(TERM), ProvisionAddress.parse(row.get(DEFINITION))));
  }

  private List<Reference> references(Condition which) {
    return database
        .select(
            FROM,
            STARTS_AT,
            WORDS,
            OUTCOME,
            TO_PROVISION,
            OUTSIDE_ACT,
            PLACE,
            DIVISION_ACT,
            DIVISION_NAME)
        .from(REFERENCES)
        .join(PROVISIONS)
        .on(ADDRESS.eq(FROM))
        .join(ACTS)
        .on(ACT_KEY.eq(PROVISION_ACT))
        .leftJoin(DIVISIONS)
        .on(DIVISION_ADDRESS.eq(TO_DIVISION))
        .where(which)
        .orderBy(PLACE_OF_ACT, PLACE_IN_ACT, PLACE_IN_PROVISION)
        .fetch(row ->
            new Reference(
                ProvisionAddress.parse(row.get(FROM)),
                row.get(STARTS_AT),
                row.get(WORDS),
                target(row)));
  }

  private static ReferenceTarget target(Record row) {
    return switch (row.get(OUTCOME)) {
      case "PROVISION" -> new ToProvision(ProvisionAddress.parse(row.get(TO_PROVISION)));
      case "DIVISION" -> new ToDivision(row.get(DIVISION_ACT), row.get(DIVISION_NAME));
      case "OUTSIDE_ACT" -> new ToOutsideAct(row.get(OUTSIDE_ACT), row.get(PLACE));
      case "ANNEX" -> new ToAnnex(row.get(PLACE));
      default -> new NotUnderstood();
    };
  }

  private static Condition isOrIsInside(Field<String> address, ProvisionAddress provision) {
    return address.eq(provision.toString()).or(address.startsWith(provision + "("));
  }

  private static Field<String> text(String table, String column) {
    return field(name(SCHEMA, table, column), String.class);
  }

  private static Field<Integer> number(String table, String column) {
    return field(name(SCHEMA, table, column), Integer.class);
  }
}
