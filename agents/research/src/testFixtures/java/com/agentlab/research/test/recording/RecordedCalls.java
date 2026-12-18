package com.agentlab.research.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.recording.ModelRecording;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.StreamSupport;

@NoArgsConstructor(access = PRIVATE)
public final class RecordedCalls {

  public static List<String> searchQueries(ModelRecording recording) {
    return recording.replies().stream()
        .flatMap(reply -> StreamSupport.stream(reply.path("content").spliterator(), false))
        .filter(block -> "wiki_search".equals(block.path("name").asString("")))
        .map(block -> block.path("input").path("query").asString(""))
        .toList();
  }
}
