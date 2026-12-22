package com.agentlab.coach.domain.review;

import com.agentlab.coach.domain.session.Learner;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository {

  List<Review> all(Learner learner);

  List<Review> allToAnswer(Learner learner);

  boolean add(Review review);

  OpenAsking open(Learner learner, String question, int asking);

  void showHint(Learner learner, String question, int asking);

  Optional<OpenAsking> opened(Learner learner, String question, int asking);

  void deleteAll(Learner learner);
}
