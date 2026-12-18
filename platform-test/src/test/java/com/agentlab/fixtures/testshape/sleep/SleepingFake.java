package com.agentlab.fixtures.testshape.sleep;

public final class SleepingFake {

  public String slowly() throws InterruptedException {
    Thread.sleep(10);
    return "done";
  }
}
