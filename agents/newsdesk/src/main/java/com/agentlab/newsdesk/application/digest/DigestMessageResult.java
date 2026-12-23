package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;

import org.jspecify.annotations.Nullable;

public sealed interface DigestMessageResult {

  record Tried(@Nullable RunId runId, Posting posting) implements DigestMessageResult {}

  record NoDigest(DigestRun run) implements DigestMessageResult {}

  record SentBefore() implements DigestMessageResult {}
}
