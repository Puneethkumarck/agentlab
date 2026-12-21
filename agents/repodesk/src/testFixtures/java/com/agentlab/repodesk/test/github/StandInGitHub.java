package com.agentlab.repodesk.test.github;

import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.ok;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.Request;
import com.github.tomakehurst.wiremock.http.RequestMethod;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

public final class StandInGitHub implements AutoCloseable {

  public static final String REPOSITORY = MadeUpShop.REPOSITORY;
  public static final String TOKEN = "github_pat_stand_in_read_token_of_tests";
  public static final String BLOB =
      "https://github.com/" + REPOSITORY + "/blob/" + MadeUpShop.COMMIT + "/";
  public static final String PAGES = "https://github.com/" + REPOSITORY + "/";
  public static final String READ = "get_file_contents";
  public static final String SEARCH = "search_code";

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final List<GitHubCall> calls = new CopyOnWriteArrayList<>();
  private final Map<String, Map<String, Object>> scripted = new ConcurrentHashMap<>();
  private final Map<String, Runnable> changes = new ConcurrentHashMap<>();
  private final AtomicInteger failures = new AtomicInteger();
  private final AtomicInteger unauthorized = new AtomicInteger();
  private final WireMockServer server =
      new WireMockServer(
          options().dynamicPort().bindAddress("127.0.0.1").extensions(new McpServer()));

  private final RepositoryCopy copy;
  private volatile ServedRepository repository;
  private volatile ServedProject project;

  private final class McpServer implements ResponseDefinitionTransformerV2 {

    @Override
    public String getName() {
      return "github-mcp-server";
    }

    @Override
    public ResponseDefinition transform(ServeEvent event) {
      return answer(event.getRequest()).build();
    }
  }

  private StandInGitHub(RepositoryCopy copy) {
    this.copy = copy;
    this.repository = new ServedRepository(copy);
    this.project = new ServedProject(copy);
  }

  public static StandInGitHub start() {
    return serving(MadeUpShop.load());
  }

  public static StandInGitHub serving(RepositoryCopy copy) {
    var gitHub = new StandInGitHub(copy);
    gitHub.server.stubFor(any(anyUrl()).willReturn(ok()));
    gitHub.server.start();
    return gitHub;
  }

  public String url() {
    return "http://127.0.0.1:" + server.port();
  }

  public String repository() {
    return copy.repository();
  }

  public List<GitHubCall> calls() {
    return List.copyOf(calls);
  }

  public int unauthorized() {
    return unauthorized.get();
  }

  public void addFile(String path, String text) {
    repository.put(path, text);
  }

  public void addIssue(int number, String title, String body) {
    project.addIssue(number, title, body);
  }

  public void putLog(long jobId, String text) {
    project.putLog(jobId, text);
  }

  public void answerOnce(String tool, String text) {
    scripted.put(tool, McpResults.text(text));
  }

  public void refuseOnce(String tool, String text) {
    scripted.put(tool, McpResults.error(text));
  }

  public void duringNext(String tool, Runnable change) {
    changes.put(tool, change);
  }

  public void failCalls(int count) {
    failures.set(count);
  }

  public void reset() {
    calls.clear();
    scripted.clear();
    changes.clear();
    failures.set(0);
    unauthorized.set(0);
    repository = new ServedRepository(copy);
    project = new ServedProject(copy);
  }

  @Override
  public void close() {
    server.stop();
  }

  private ResponseDefinitionBuilder answer(Request request) {
    if (!RequestMethod.POST.equals(request.getMethod())) {
      return new ResponseDefinitionBuilder().withStatus(405);
    }
    if (!request.containsHeader("Authorization")) {
      unauthorized.incrementAndGet();
      return new ResponseDefinitionBuilder().withStatus(401).withBody("Unauthorized\n");
    }
    if (!request.getHeader("Authorization").startsWith("Bearer github_pat_")) {
      unauthorized.incrementAndGet();
      return new ResponseDefinitionBuilder()
          .withStatus(400)
          .withBody("bad request: Authorization header is badly formatted\n");
    }
    var message = JSON.readTree(request.getBodyAsString());
    return switch (message.path("method").asString()) {
      case "initialize" -> result(message, handshake(message));
      case "tools/call" -> called(request, message);
      default -> new ResponseDefinitionBuilder().withStatus(202);
    };
  }

  private static Map<String, Object> handshake(JsonNode message) {
    return Map.of(
        "protocolVersion",
        message.at("/params/protocolVersion").asString(),
        "capabilities",
        Map.of("tools", Map.of()),
        "serverInfo",
        Map.of("name", "github-mcp-server", "version", "v2.4.1"));
  }

  private ResponseDefinitionBuilder called(Request request, JsonNode message) {
    if (failures.getAndUpdate(left -> Math.max(0, left - 1)) > 0) {
      return new ResponseDefinitionBuilder().withStatus(502);
    }
    var tool = message.at("/params/name").asString();
    var arguments =
        JSON.convertValue(
            message.at("/params/arguments"), new TypeReference<Map<String, Object>>() {});
    calls.add(new GitHubCall(tool, arguments));
    return result(
        message,
        ("Bearer " + TOKEN).equals(request.getHeader("Authorization"))
            ? content(tool, arguments)
            : McpResults.error(
                "failed to get repository info: GET https://api.github.com/repos/"
                    + copy.repository()
                    + ": 401 Bad credentials []"));
  }

  private Map<String, Object> content(String tool, Map<String, Object> arguments) {
    Optional.ofNullable(changes.remove(tool)).ifPresent(Runnable::run);
    var answer = scripted.remove(tool);
    if (answer != null) {
      return answer;
    }
    try {
      return switch (tool) {
        case READ -> repository.read(arguments);
        case SEARCH -> repository.search(arguments);
        default -> project.call(tool, arguments);
      };
    } catch (UnknownQualifierException unknown) {
      return McpResults.error(unknown.getMessage());
    }
  }

  private static ResponseDefinitionBuilder result(JsonNode message, Map<String, Object> result) {
    var reply = Map.of("jsonrpc", "2.0", "id", message.get("id"), "result", result);
    return new ResponseDefinitionBuilder()
        .withStatus(200)
        .withHeader("Content-Type", "text/event-stream")
        .withBody("event: message\ndata: " + JSON.writeValueAsString(reply) + "\n\n");
  }
}
