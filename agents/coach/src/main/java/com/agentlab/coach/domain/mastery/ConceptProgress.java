package com.agentlab.coach.domain.mastery;

import com.agentlab.coach.domain.course.Concept;

import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record ConceptProgress(
    Concept concept, double mastery, ConceptState state, List<String> waitsFor, int dueQuestions) {}
