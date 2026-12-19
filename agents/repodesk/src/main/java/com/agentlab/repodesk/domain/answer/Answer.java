package com.agentlab.repodesk.domain.answer;

import java.util.List;

public record Answer(String plain, String details, List<Source> sources) {}
