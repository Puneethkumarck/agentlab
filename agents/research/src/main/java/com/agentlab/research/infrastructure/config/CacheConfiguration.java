package com.agentlab.research.infrastructure.config;

import com.agentlab.research.application.config.ToolCacheProperties;

import com.github.benmanes.caffeine.cache.Caffeine;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableCaching
public class CacheConfiguration {

  @Bean
  CacheManager cacheManager(ToolCacheProperties properties) {
    var manager = new CaffeineCacheManager();
    manager.setAllowNullValues(false);
    properties
        .specs()
        .forEach((name, spec) ->
            manager.registerCustomCache(
                name,
                Caffeine.newBuilder()
                    .expireAfterWrite(spec.ttl())
                    .maximumSize(spec.maximumSize())
                    .build()));
    return manager;
  }
}
