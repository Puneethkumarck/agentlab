package com.agentlab.repodesk.infrastructure.engine;

import com.agentlab.platform.tool.AgentTools;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.repository.CappedText;
import com.agentlab.repodesk.domain.repository.CodeSearch;
import com.agentlab.repodesk.domain.repository.FolderEntry;
import com.agentlab.repodesk.domain.repository.ReadRequest;
import com.agentlab.repodesk.domain.repository.RepositoryLookup;
import com.agentlab.repodesk.domain.repository.RepositoryRead;
import com.agentlab.repodesk.domain.repository.SearchRequest;

import java.util.ArrayList;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Component;

@Component
public class RepositoryTools implements ToolCallbackProvider {

  private final RepositoryLookup lookup;
  private final int resultMaxChars;
  private final ToolCallback[] callbacks;

  public RepositoryTools(
      RepositoryLookup lookup,
      RepodeskProperties properties,
      ProjectTools project,
      FinalAnswerTool finalAnswer) {
    this.lookup = lookup;
    this.resultMaxChars = properties.tools().resultMaxChars();
    var tools = new ArrayList<>(project.callbacks());
    tools.add(
        new RepositoryTool<>(
            GitHubToolDefinitions.of("get_file_contents"), ReadRequest.class, this::read));
    tools.add(
        new RepositoryTool<>(
            GitHubToolDefinitions.of("search_code"), SearchRequest.class, this::search));
    tools.add(finalAnswer.callback());
    this.callbacks = AgentTools.from(tools.toArray());
  }

  @Override
  public ToolCallback[] getToolCallbacks() {
    return callbacks.clone();
  }

  private RepositoryToolResult read(ReadRequest request, AnswerRunContext run) {
    var read = lookup.read(request);
    return switch (read) {
      case RepositoryRead.TextFile file -> result(cite(file, run), file.path(), file.text());
      case RepositoryRead.Folder folder ->
          result(
              cite(folder, run),
              folder.path() + "/",
              folder.entries().stream()
                  .map(RepositoryTools::line)
                  .collect(Collectors.joining("\n")));
      case RepositoryRead.BinaryFile file ->
          result(null, file.path(), "A binary file (" + file.mimeType() + "); it has no text.");
    };
  }

  private RepositoryToolResult search(SearchRequest request, AnswerRunContext run) {
    var search = lookup.search(request);
    return result(null, null, text(search));
  }

  private static int cite(RepositoryRead read, AnswerRunContext run) {
    return run.sources().add(new Source(read.path(), read.url()));
  }

  private RepositoryToolResult result(
      @Nullable Integer source, @Nullable String path, String text) {
    var capped = CappedText.of(text, resultMaxChars);
    var cut =
        capped.cut()
            ? "Cut: these are the first %d of %d characters."
                .formatted(capped.text().length(), capped.fullLength())
            : null;
    return new RepositoryToolResult(source, path, capped.text(), cut);
  }

  private static String line(FolderEntry entry) {
    return entry.folder() ? entry.path() + "/" : entry.path() + " (" + entry.size() + " bytes)";
  }

  private static String text(CodeSearch search) {
    return search.matches().stream()
        .map(match -> "## " + match.path() + "\n" + String.join("\n...\n", match.fragments()))
        .collect(Collectors.joining("\n\n", search.total() + " files match.\n\n", ""))
        .strip();
  }
}
