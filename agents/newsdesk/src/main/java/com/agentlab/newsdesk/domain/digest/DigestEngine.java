package com.agentlab.newsdesk.domain.digest;

import com.agentlab.newsdesk.domain.newsday.NewsDay;

public interface DigestEngine {

  FinishedRun digest(NewsDay day, Variant variant, boolean fresh);
}
