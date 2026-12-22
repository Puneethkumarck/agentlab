package com.agentlab.coach.domain.episode;

import com.agentlab.coach.domain.session.Learner;

import java.util.List;
import java.util.Optional;

public interface EpisodeRepository {

  boolean add(Learner learner, Episode episode, String searchText, Embedding embedding);

  Optional<Episode> newest(Learner learner);

  List<Episode> search(Learner learner, RecallQuery query, Embedding embedding);
}
