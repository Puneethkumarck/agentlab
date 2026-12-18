package com.agentlab.platform.model;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = ModelTestApplication.class, properties = "spring.config.name=model-agent")
abstract class ModelIntegrationTest {}
