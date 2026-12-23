package com.agentlab.platform.slack.testfixture.compliant;

import org.springframework.context.SmartLifecycle;

public record SlackUsesSpring(SmartLifecycle lifecycle) {}
