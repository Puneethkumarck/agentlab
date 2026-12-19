package com.agentlab.repodesk.test.eval;

import org.springframework.ai.decision.DecisionModel;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
class DecisionRecorderConfiguration {

  @Bean
  static BeanPostProcessor recordingDecisionModel() {
    return new BeanPostProcessor() {
      @Override
      public Object postProcessAfterInitialization(Object bean, String beanName) {
        return bean instanceof DecisionModel model && !(bean instanceof RecordingDecisionModel)
            ? new RecordingDecisionModel(model)
            : bean;
      }
    };
  }
}
