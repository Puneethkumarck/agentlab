package com.agentlab.newsdesk.domain.label;

import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Optional;

public interface LabelSheetRepository {

  Optional<LabelSheet> find(LocalDate date, LabelPass pass);

  Path writeBlank(NewsDay day, LabelPass pass);
}
