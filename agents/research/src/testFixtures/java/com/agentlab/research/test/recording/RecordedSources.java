package com.agentlab.research.test.recording;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.recording.ModelRecording;
import com.agentlab.research.api.model.SourceResponse;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class RecordedSources {

  public static List<SourceResponse> inCallOrder(
      ModelRecording recording, Map<String, SourceResponse> sourceByTool) {
    return recording.replies().stream()
        .flatMap(reply -> RecordingCheck.tools(reply).stream())
        .filter(sourceByTool::containsKey)
        .map(sourceByTool::get)
        .toList();
  }
}
