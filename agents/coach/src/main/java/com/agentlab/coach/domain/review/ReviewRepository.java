package com.agentlab.coach.domain.review;

import com.agentlab.coach.domain.session.Learner;

import java.util.List;

public interface ReviewRepository {

  List<Review> all(Learner learner);

  boolean add(Review review);

  void deleteAll(Learner learner);
}
