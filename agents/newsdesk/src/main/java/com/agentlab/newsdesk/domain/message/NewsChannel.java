package com.agentlab.newsdesk.domain.message;

public interface NewsChannel {

  String id();

  boolean isSetUp();

  Posting post(DigestMessage message);
}
