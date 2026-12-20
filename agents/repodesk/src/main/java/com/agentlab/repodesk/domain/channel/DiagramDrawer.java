package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Diagram;

public interface DiagramDrawer {

  byte[] png(Diagram diagram);
}
