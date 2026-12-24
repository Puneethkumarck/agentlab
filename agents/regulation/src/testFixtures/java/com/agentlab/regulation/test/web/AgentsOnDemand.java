package com.agentlab.regulation.test.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.MINUTES;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.postgres.TestDatabase;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

record AgentsOnDemand(String jar, HttpServer control, Map<String, OwnAgent> started)
    implements AutoCloseable {

  private static final long LOCK_OF_AN_INSTANCE_STORING_THE_ACTS = 0x4147_4c5f_5245_4700L;

  static AgentsOnDemand serve(String jar) throws IOException {
    var control = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    var agents = new AgentsOnDemand(jar, control, new ConcurrentHashMap<>());
    control.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
    control.createContext("/", agents::answer);
    control.start();
    return agents;
  }

  String address() {
    return "http://127.0.0.1:" + control.getAddress().getPort();
  }

  private void answer(HttpExchange exchange) throws IOException {
    try (exchange) {
      try {
        switch (exchange.getRequestMethod()) {
          case "POST" -> startOne(exchange);
          case "DELETE" -> letGo(exchange);
          default -> exchange.sendResponseHeaders(405, -1);
        }
      } catch (Exception failure) {
        System.err.println("AgentsOnDemand failed: " + failure);
        exchange.sendResponseHeaders(500, -1);
      }
    }
  }

  private void startOne(HttpExchange exchange) throws Exception {
    var laws = exchange.getRequestURI().getPath();
    if (!Set.of("/held", "/stored", "/real").contains(laws)) {
      exchange.sendResponseHeaders(404, -1);
      return;
    }
    var held = laws.equals("/held");
    var corpus = laws.equals("/real") ? AgentProgram.REAL_ACTS : AgentProgram.MADE_UP_ACTS;
    var database = SharedPostgres.newDatabase();
    var lock = lock(database);
    if (!held) {
      lock.close();
    }
    var agent = new OwnAgent(AgentProgram.start(jar, database, corpus), lock);
    var path = "/" + UUID.randomUUID();
    started.put(path, agent);
    var address = agent.program().address().get(1, MINUTES).getBytes(UTF_8);
    if (!held) {
      agent.program().awaitReadiness();
    }
    exchange.getResponseHeaders().set("Location", path);
    exchange.sendResponseHeaders(201, address.length);
    exchange.getResponseBody().write(address);
  }

  private void letGo(HttpExchange exchange) throws Exception {
    var agent = started.get(exchange.getRequestURI().getPath());
    if (agent == null) {
      exchange.sendResponseHeaders(404, -1);
      return;
    }
    agent.lock().close();
    exchange.sendResponseHeaders(204, -1);
  }

  private static Connection lock(TestDatabase database) throws SQLException {
    var connection =
        DriverManager.getConnection(database.url(), database.username(), database.password());
    try (var statement = connection.prepareStatement("SELECT pg_advisory_lock(?)")) {
      statement.setLong(1, LOCK_OF_AN_INSTANCE_STORING_THE_ACTS);
      statement.execute();
    }
    return connection;
  }

  @Override
  public void close() {
    control.stop(0);
    started.values().parallelStream().forEach(OwnAgent::close);
  }

  record OwnAgent(AgentProgram program, Connection lock) implements AutoCloseable {

    @Override
    public void close() {
      try (program) {
        lock.close();
      } catch (SQLException gone) {
        System.err.println("The lock was gone already: " + gone.getMessage());
      }
    }
  }
}
