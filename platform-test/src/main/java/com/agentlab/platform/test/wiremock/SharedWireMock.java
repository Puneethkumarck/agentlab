package com.agentlab.platform.test.wiremock;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static lombok.AccessLevel.PRIVATE;

import com.github.tomakehurst.wiremock.WireMockServer;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class SharedWireMock {

  private static final WireMockServer SERVER = start();

  public static WireMockServer server() {
    return SERVER;
  }

  public static String baseUrl() {
    return SERVER.baseUrl();
  }

  private static WireMockServer start() {
    var server = new WireMockServer(options().dynamicPort().extensions(new StageReplies()));
    server.start();
    Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
    return server;
  }
}
