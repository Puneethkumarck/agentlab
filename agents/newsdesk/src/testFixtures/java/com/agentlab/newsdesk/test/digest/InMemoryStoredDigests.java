package com.agentlab.newsdesk.test.digest;

import com.agentlab.newsdesk.domain.digest.DigestKey;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.digest.StoredDigest;
import com.agentlab.newsdesk.domain.digest.StoredDigestRepository;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryStoredDigests implements StoredDigestRepository {

  public static final Instant BUILT_AT = Instant.parse("2026-02-11T06:00:00Z");

  private final Map<DigestKey, StoredDigest> stored = new HashMap<>();

  public List<DigestRun> runs() {
    return stored.values().stream().<DigestRun>map(StoredDigest::run).toList();
  }

  @Override
  public Optional<StoredDigest> find(DigestKey key, NewsDay day) {
    return Optional.ofNullable(stored.get(key));
  }

  @Override
  public void save(DigestKey key, DigestRun.Storable run) {
    stored.put(key, new StoredDigest(run, BUILT_AT));
  }
}
