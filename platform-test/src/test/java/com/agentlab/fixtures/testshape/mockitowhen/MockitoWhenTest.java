package com.agentlab.fixtures.testshape.mockitowhen;

import com.agentlab.fixtures.testshape.Port;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MockitoWhenTest {

  @Test
  void shouldStubWithWhen() {
    var port = Mockito.mock(Port.class);
    Mockito.when(port.find("key")).thenReturn("value");
  }
}
