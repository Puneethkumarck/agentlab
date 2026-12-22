package com.agentlab.coach.infrastructure.course;

import static java.util.Objects.requireNonNullElse;

import java.util.List;

import org.jspecify.annotations.Nullable;

/** What the file leaves out is empty here, so that the domain can say which concept lacks it. */
record CourseFile(@Nullable String title, @Nullable List<Entry> concepts) {

  CourseFile {
    title = requireNonNullElse(title, "");
    concepts = requireNonNullElse(concepts, List.of());
  }

  record Entry(
      @Nullable String id,
      @Nullable String title,
      @Nullable List<String> needs,
      @Nullable String note,
      @Nullable List<QuestionEntry> questions) {

    Entry {
      id = requireNonNullElse(id, "");
      title = requireNonNullElse(title, "");
      needs = requireNonNullElse(needs, List.of());
      note = requireNonNullElse(note, "");
      questions = requireNonNullElse(questions, List.of());
    }
  }

  record QuestionEntry(
      @Nullable String id,
      @Nullable String text,
      @Nullable List<String> keyPoints,
      @Nullable String hint) {

    QuestionEntry {
      id = requireNonNullElse(id, "");
      text = requireNonNullElse(text, "");
      keyPoints = requireNonNullElse(keyPoints, List.of());
      hint = requireNonNullElse(hint, "");
    }
  }
}
