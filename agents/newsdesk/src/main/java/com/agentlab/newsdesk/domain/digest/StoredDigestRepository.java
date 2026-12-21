package com.agentlab.newsdesk.domain.digest;

import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.util.Optional;

public interface StoredDigestRepository {

  Optional<StoredDigest> find(DigestKey key, NewsDay day);

  void save(DigestKey key, DigestRun.Storable run);
}
