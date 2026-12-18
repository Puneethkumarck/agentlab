package com.agentlab.platform.guard;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.audit.AuditEvent;
import com.agentlab.platform.audit.AuditLog;
import com.agentlab.platform.audit.GuardStage;
import com.agentlab.platform.audit.GuardVerdict;
import com.agentlab.platform.run.RunContext;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class GuardFixtures {

  public static AuditEvent.GuardDecision decision(
      RunContext run, GuardStage stage, String guard, GuardVerdict verdict, @Nullable String rule) {
    return new AuditEvent.GuardDecision(run.id().toString(), stage, guard, verdict, rule);
  }

  public static Guard forbiddenGuard() {
    return new Guard() {
      @Override
      public String name() {
        return "forbidden";
      }

      @Override
      public Optional<String> check(String text) {
        return text.contains("forbidden") ? Optional.of("forbidden word") : Optional.empty();
      }
    };
  }

  public static final class FailingGuard implements Guard {

    @Override
    public String name() {
      return "failing";
    }

    @Override
    public Optional<String> check(String text) {
      throw new IllegalStateException("guard down");
    }
  }

  public static final class HangingGuard implements Guard {

    @Override
    public String name() {
      return "hanging";
    }

    @Override
    public Optional<String> check(String text) {
      try {
        new CountDownLatch(1).await(5, TimeUnit.SECONDS);
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
      }
      return Optional.empty();
    }
  }

  public static class RecordingAuditLog implements AuditLog {

    private final List<AuditEvent> events = new ArrayList<>();

    @Override
    public synchronized void record(AuditEvent event) {
      events.add(event);
    }

    public synchronized List<AuditEvent> decisions() {
      return events.stream().filter(AuditEvent.GuardDecision.class::isInstance).toList();
    }
  }
}
