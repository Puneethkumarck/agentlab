package com.agentlab.repodesk.test.slack;

import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class WorkThreads extends AbstractExecutorService {

  private static final Duration LONGEST_IN_A_TEST = Duration.ofSeconds(20);

  private final Duration longest;
  private final AtomicInteger count = new AtomicInteger();
  private final List<Thread> started = new CopyOnWriteArrayList<>();
  private final AtomicBoolean atOnce = new AtomicBoolean();
  private final ExecutorService threads = Executors.newThreadPerTaskExecutor(this::newThread);

  public WorkThreads() {
    this(LONGEST_IN_A_TEST);
  }

  public WorkThreads(Duration longest) {
    this.longest = longest;
  }

  @Override
  public void execute(Runnable work) {
    threads.execute(work);
    if (atOnce.get()) {
      awaitDone();
    }
  }

  @Override
  public void shutdown() {
    threads.shutdown();
  }

  @Override
  public List<Runnable> shutdownNow() {
    return threads.shutdownNow();
  }

  @Override
  public boolean isShutdown() {
    return threads.isShutdown();
  }

  @Override
  public boolean isTerminated() {
    return threads.isTerminated();
  }

  @Override
  public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
    return threads.awaitTermination(timeout, unit);
  }

  private Thread newThread(Runnable work) {
    var thread = Thread.ofVirtual().unstarted(work);
    started.add(thread);
    count.incrementAndGet();
    return thread;
  }

  public void finishWorkBeforeGoingOn() {
    atOnce.set(true);
  }

  public void reset() {
    atOnce.set(false);
    count.set(0);
  }

  public void awaitDone(int events) {
    await().atMost(longest).until(() -> count.get() >= events);
    awaitDone();
  }

  public void awaitDone() {
    for (var thread : started) {
      try {
        if (!thread.join(longest)) {
          throw new AssertionError("Work on a message is still running after " + longest);
        }
      } catch (InterruptedException interrupted) {
        Thread.currentThread().interrupt();
        throw new AssertionError("Interrupted while work was running", interrupted);
      }
      started.remove(thread);
    }
  }
}
