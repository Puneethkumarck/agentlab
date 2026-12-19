package com.agentlab.repodesk.test.frozen;

import static java.nio.charset.StandardCharsets.UTF_8;

import com.agentlab.repodesk.test.github.MadeUpShop;
import com.agentlab.repodesk.test.github.RepositoryCopy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public record SmallCheckout(Path folder, RepositoryCopy served) {

  public static SmallCheckout in(Path temporary, Map<String, String> moreFiles) {
    var shop = MadeUpShop.load();
    var origin = temporary.resolve("origin");
    try {
      for (var file : shop.files().entrySet()) {
        write(origin.resolve(file.getKey()), file.getValue());
      }
      for (var file : moreFiles.entrySet()) {
        write(origin.resolve(file.getKey()), file.getValue().getBytes(UTF_8));
      }
    } catch (IOException failure) {
      throw new CopyFailedException("the small repository cannot be written", failure);
    }
    git(origin, "init", "--quiet", "--initial-branch", "main");
    git(origin, "add", "--all");
    git(origin, "commit", "--quiet", "--message", "The shop");
    git(temporary, "clone", "--quiet", "origin", "checkout");
    var folder = temporary.resolve("checkout");
    var commit = new GitCheckout(folder).fetchMain();
    return new SmallCheckout(
        folder, new RepositoryCopy(shop.repository(), commit, shop.files(), shop.project()));
  }

  private static void write(Path file, byte[] bytes) throws IOException {
    Files.createDirectories(file.getParent());
    Files.write(file, bytes);
  }

  private static void git(Path folder, String... arguments) {
    var command =
        new ArrayList<>(
            List.of(
                "git",
                "-C",
                folder.toString(),
                "-c",
                "user.name=Shop",
                "-c",
                "user.email=shop@example.com",
                "-c",
                "commit.gpgsign=false"));
    command.addAll(List.of(arguments));
    try {
      if (new ProcessBuilder(command).inheritIO().start().waitFor() != 0) {
        throw new CopyFailedException("git " + arguments[0] + " failed");
      }
    } catch (IOException failure) {
      throw new CopyFailedException("git did not start", failure);
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
      throw new CopyFailedException("stopped while git was running", stopped);
    }
  }
}
