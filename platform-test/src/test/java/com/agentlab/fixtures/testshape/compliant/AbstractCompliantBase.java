package com.agentlab.fixtures.testshape.compliant;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
abstract class AbstractCompliantBase {

  protected String saved(String value) {
    return value;
  }
}
