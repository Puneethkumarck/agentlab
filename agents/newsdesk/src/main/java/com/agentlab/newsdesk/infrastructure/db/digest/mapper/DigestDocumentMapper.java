package com.agentlab.newsdesk.infrastructure.db.digest.mapper;

import com.agentlab.newsdesk.domain.digest.Digest;
import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.domain.digest.DraftStory;
import com.agentlab.newsdesk.domain.digest.Story;
import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.infrastructure.db.digest.DigestDocument;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface DigestDocumentMapper {

  DigestDocument toDocument(Digest digest);

  @Mapping(target = "items", source = "citations")
  DigestDocument.StoryDocument toDocument(Story story);

  DraftDigest toDraft(DigestDocument document);

  @Mapping(target = "citations", source = "items")
  DraftStory toDraft(DigestDocument.StoryDocument story);

  default Integer toNumber(FeedItem item) {
    return item.number();
  }
}
