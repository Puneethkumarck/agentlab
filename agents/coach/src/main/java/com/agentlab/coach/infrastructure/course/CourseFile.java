package com.agentlab.coach.infrastructure.course;

import java.util.List;

record CourseFile(String title, List<Entry> concepts) {

  record Entry(
      String id, String title, List<String> needs, String note, List<QuestionEntry> questions) {}

  record QuestionEntry(String id, String text, List<String> keyPoints, String hint) {}
}
