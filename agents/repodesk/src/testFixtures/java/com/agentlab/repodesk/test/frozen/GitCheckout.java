package com.agentlab.repodesk.test.frozen;

import static java.nio.charset.StandardCharsets.UTF_8;

import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
final class GitCheckout {

  private final Path folder;

  String fetchMain() {
    git("fetch", "--quiet", "origin", "main");
    return new String(git("rev-parse", "FETCH_HEAD"), UTF_8).strip();
  }

  Map<String, byte[]> filesAt(String commit) {
    try {
      return FrozenCopy.unzipped(git("archive", "--format=zip", commit));
    } catch (IOException failure) {
      throw new CopyFailedException("the files of " + commit + " cannot be read", failure);
    }
  }

  private byte[] git(String... arguments) {
    var command = new ArrayList<>(List.of("git", "-C", folder.toString()));
    command.addAll(List.of(arguments));
    try {
      var process =
          new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start();
      var output = process.getInputStream().readAllBytes();
      if (process.waitFor() != 0) {
        throw new CopyFailedException("git " + arguments[0] + " failed");
      }
      return output;
    } catch (IOException failure) {
      throw new CopyFailedException("git " + arguments[0] + " did not start", failure);
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
      throw new CopyFailedException("stopped while git was running", stopped);
    }
  }
}
