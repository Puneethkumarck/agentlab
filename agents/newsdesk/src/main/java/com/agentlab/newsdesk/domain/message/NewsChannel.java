package com.agentlab.newsdesk.domain.message;

public interface NewsChannel {

  String id();

  Posting post(DigestMessage message);
}
