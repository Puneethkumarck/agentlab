package com.agentlab.research.infrastructure.config;

import com.agentlab.research.application.config.ToolCacheProperties;
import com.agentlab.research.domain.wikipedia.WikipediaArticle;

import com.github.benmanes.caffeine.cache.Caffeine;

import java.util.List;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfiguration {

  static final List<String> TOOL_CACHES =
      List.of(
          "wikipedia-search",
          "wikipedia-page",
          "exchange-rate",
          "geocoding",
          "weather-current",
          "weather-forecast-day",
          "weather-archive-day");

  @Bean
  CacheManager cacheManager(ToolCacheProperties properties) {
    var missing =
        TOOL_CACHES.stream().filter(name -> !properties.specs().containsKey(name)).toList();
    if (!missing.isEmpty()) {
      throw new IllegalStateException(
          "No cache spec for %s; set application.cache.specs.<name>".formatted(missing));
    }
    var manager = new CaffeineCacheManager();
    manager.setAllowNullValues(false);
    manager.setCacheNames(properties.specs().keySet());
    properties
        .specs()
        .forEach((name, spec) -> manager.registerCustomCache(name, build(name, spec)));
    return manager;
  }

  private static com.github.benmanes.caffeine.cache.Cache<Object, Object> build(
      String name, ToolCacheProperties.Spec spec) {
    var builder = Caffeine.newBuilder().expireAfterWrite(spec.ttl());
    if (spec.maximumTextChars() != null && spec.maximumSize() == null) {
      return builder
          .maximumWeight(spec.maximumTextChars())
          .weigher(CacheConfiguration::textChars)
          .build();
    }
    if (spec.maximumSize() != null && spec.maximumTextChars() == null) {
      return builder.maximumSize(spec.maximumSize()).build();
    }
    throw new IllegalStateException(
        "Cache %s needs exactly one of maximum-size and maximum-text-chars".formatted(name));
  }

  private static int textChars(Object key, Object value) {
    return value instanceof WikipediaArticle article ? Math.max(1, article.extract().length()) : 1;
  }
}
