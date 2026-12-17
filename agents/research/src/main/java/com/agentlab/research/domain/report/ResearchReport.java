package com.agentlab.research.domain.report;

import java.util.List;

public record ResearchReport(String answer, List<Citation> citations, List<Source> sources) {}
