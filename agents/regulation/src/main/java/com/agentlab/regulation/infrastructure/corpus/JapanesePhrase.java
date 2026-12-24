package com.agentlab.regulation.infrastructure.corpus;

import java.util.List;
import java.util.Optional;

sealed interface JapanesePhrase {

  record Law(JapaneseLawName name) implements JapanesePhrase {}

  record Places(List<Member> members, Optional<JapaneseLawName> law, boolean isAppliedThrough)
      implements JapanesePhrase {

    public Places {
      members = List.copyOf(members);
    }
  }

  enum Link {
    FIRST,
    NEXT,
    THROUGH
  }

  sealed interface Member {

    Link link();

    boolean opensAReference();

    int start();

    int end();

    Optional<Bracket> bracket();

    Member followedBy(Bracket bracket);
  }

  record InDivision(String words, Link link, int start, int end, Optional<Bracket> bracket)
      implements Member {

    @Override
    public boolean opensAReference() {
      return true;
    }

    @Override
    public InDivision followedBy(Bracket next) {
      return new InDivision(words, link, start, end, Optional.of(next));
    }
  }

  record InArticle(
      List<Step> steps,
      Link link,
      boolean opensAReference,
      int end,
      Optional<InArticle> owner,
      Optional<Bracket> bracket)
      implements Member {

    public InArticle {
      steps = List.copyOf(steps);
    }

    @Override
    public int start() {
      return steps.getFirst().start();
    }

    @Override
    public InArticle followedBy(Bracket next) {
      return new InArticle(steps, link, opensAReference, end, owner, Optional.of(next));
    }

    InArticle ownedBy(InArticle its, int upTo) {
      return new InArticle(steps, link, opensAReference, upTo, Optional.of(its), bracket);
    }

    InArticle endingAt(int upTo) {
      return new InArticle(steps, link, opensAReference, upTo, owner, bracket);
    }

    InArticle upTo(int step) {
      return new InArticle(
          steps.subList(0, step),
          link,
          opensAReference,
          steps.get(step - 1).end(),
          Optional.empty(),
          Optional.empty());
    }

    InArticle from(int step) {
      return new InArticle(steps.subList(step, steps.size()), Link.NEXT, true, end, owner, bracket);
    }
  }

  record Step(JapanesePlaceLevel level, Way way, String label, int count, int start, int end) {}

  enum Way {
    NUMBER,
    PRECEDING,
    FOLLOWING,
    THAT,
    THOSE,
    THIS
  }

  record Bracket(List<JapanesePhrase> phrases, boolean isAboutThePlaceBefore) {

    public Bracket {
      phrases = List.copyOf(phrases);
    }
  }
}
