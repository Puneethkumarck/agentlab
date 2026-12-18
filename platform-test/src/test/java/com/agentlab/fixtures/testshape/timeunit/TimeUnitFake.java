package com.agentlab.fixtures.testshape.timeunit;

import java.util.concurrent.TimeUnit;

public final class TimeUnitFake {

  public String slowly() throws InterruptedException {
    TimeUnit.MILLISECONDS.sleep(10);
    return "done";
  }
}
