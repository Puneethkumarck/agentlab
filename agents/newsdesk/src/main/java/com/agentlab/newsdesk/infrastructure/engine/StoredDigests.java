package com.agentlab.newsdesk.infrastructure.engine;

import com.agentlab.newsdesk.domain.digest.DigestKey;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.FinishedRun;
import com.agentlab.newsdesk.domain.digest.StoredDigest;
import com.agentlab.newsdesk.domain.digest.StoredDigestRepository;
import com.agentlab.newsdesk.domain.digest.Variant;
import com.agentlab.newsdesk.domain.newsday.NewsDay;
import com.agentlab.platform.checkpoint.CheckpointKey;
import com.agentlab.platform.run.RunContext;

import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoredDigests {

  private final StoredDigestRepository repository;
  private final ObservationRegistry observations;

  Optional<FinishedRun> find(CheckpointKey key, NewsDay day, Variant variant) {
    var stored = repository.find(keyOf(key), day);
    stored.ifPresent(digest -> trace(digest, variant));
    return stored.map(FinishedRun::of);
  }

  void keep(CheckpointKey key, RunContext run, DigestRun ended) {
    if (ended instanceof DigestRun.Storable storable && !run.onFallbackModel()) {
      repository.save(keyOf(key), storable);
    }
  }

  private void trace(StoredDigest digest, Variant variant) {
    var run = digest.run();
    Observation.createNotStarted("newsdesk.stored.digest", observations)
        .contextualName("newsdesk stored digest")
        .lowCardinalityKeyValue("newsdesk.stored.variant", variant.id())
        .lowCardinalityKeyValue("newsdesk.stored.outcome", run.outcome().name())
        .highCardinalityKeyValue("newsdesk.stored.run_id", run.runId().toString())
        .highCardinalityKeyValue("newsdesk.stored.built_at", digest.builtAt().toString())
        .start()
        .stop();
  }

  private static DigestKey keyOf(CheckpointKey key) {
    return new DigestKey(key.request(), key.versions());
  }
}
