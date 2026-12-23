package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.test.support.RecordingChatModel;
import com.agentlab.platform.run.ModelPrices;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

@TestConfiguration(proxyBeanMethods = false)
class StoppableModelConfiguration {

  @Bean
  static BeanPostProcessor stoppableChatModel(ObjectProvider<ModelPrices> prices) {
    return new BeanPostProcessor() {
      @Override
      public Object postProcessAfterInitialization(Object bean, String beanName) {
        return bean instanceof ChatModel model && !(bean instanceof StoppableChatModel)
            ? new StoppableChatModel(new RecordingChatModel(model, prices::getObject))
            : bean;
      }
    };
  }
}
