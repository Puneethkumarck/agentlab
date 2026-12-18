package com.agentlab.fixtures.testshape.inorder;

import com.agentlab.fixtures.testshape.Port;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class InOrderVerifyTest {

  @Test
  void shouldVerifyInOrder() {
    var port = Mockito.mock(Port.class);
    Mockito.inOrder(port).verify(port).find("key");
  }
}
