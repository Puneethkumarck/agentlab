package com.agentlab.research.domain.wikipedia;

import com.agentlab.research.domain.report.WikipediaSource;

public record PageRead(WikipediaSource source, WikipediaExtract extract) {}
