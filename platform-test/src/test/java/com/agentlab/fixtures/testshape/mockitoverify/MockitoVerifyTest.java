package com.agentlab.fixtures.testshape.mockitoverify;

import com.agentlab.fixtures.testshape.Port;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MockitoVerifyTest {

  @Test
  void shouldVerify() {
    var port = Mockito.mock(Port.class);
    port.find("key");
    Mockito.verify(port).find("key");
  }
}
