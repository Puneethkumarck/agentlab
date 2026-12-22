package com.agentlab.fixtures.testshape.mockitolenient;

import com.agentlab.fixtures.testshape.Port;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MockitoLenientTest {

  @Test
  void shouldStubLeniently() {
    var port = Mockito.mock(Port.class);
    Mockito.lenient().when(port.find("key")).thenReturn("value");
  }
}
