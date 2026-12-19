package com.agentlab.newsdesk.api.model;

import java.util.List;

public record DigestResponse(
    List<StoryResponse> stories, int storiesNotShown, boolean storiesNotShownApproximate) {}
