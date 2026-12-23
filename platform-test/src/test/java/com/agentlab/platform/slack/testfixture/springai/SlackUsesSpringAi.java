package com.agentlab.platform.slack.testfixture.springai;

import org.springframework.ai.chat.client.ChatClient;

public record SlackUsesSpringAi(ChatClient client) {}
