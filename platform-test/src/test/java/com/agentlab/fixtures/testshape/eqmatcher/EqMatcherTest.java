package com.agentlab.fixtures.testshape.eqmatcher;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;

import com.agentlab.fixtures.testshape.Port;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class EqMatcherTest {

  @Test
  void shouldStubWithEq() {
    var port = Mockito.mock(Port.class);
    given(port.find(eq("key"))).willReturn("value");
  }
}
