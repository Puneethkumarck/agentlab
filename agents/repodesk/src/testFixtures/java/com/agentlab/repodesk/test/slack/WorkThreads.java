package com.agentlab.repodesk.test.slack;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ThreadFactory;

public final class WorkThreads implements ThreadFactory {

  private static final Duration LONGEST = Duration.ofSeconds(20);

  private final List<Thread> started = new CopyOnWriteArrayList<>();

  @Override
  public Thread newThread(Runnable work) {
    var thread = Thread.ofVirtual().unstarted(work);
    started.add(thread);
    return thread;
  }

  public void awaitDone() {
    for (var thread : started) {
      try {
        if (!thread.join(LONGEST)) {
          throw new AssertionError("Work on a message is still running after " + LONGEST);
        }
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
        throw new AssertionError("Interrupted while work was running", interrupted);
      }
      started.remove(thread);
    }
  }
}
