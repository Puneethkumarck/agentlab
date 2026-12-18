package com.agentlab.fixtures.testshape.anymatcher;

import static org.mockito.BDDMockito.any;
import static org.mockito.BDDMockito.given;

import com.agentlab.fixtures.testshape.Port;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class AnyMatcherTest {

  @Test
  void shouldStubWithAny() {
    var port = Mockito.mock(Port.class);
    given(port.find(any())).willReturn("value");
  }
}
