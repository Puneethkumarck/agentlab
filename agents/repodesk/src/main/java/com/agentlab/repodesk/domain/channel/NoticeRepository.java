package com.agentlab.repodesk.domain.channel;

import java.time.LocalDate;

public interface NoticeRepository {

  boolean claim(LocalDate day, MessageRef message);

  void giveBack(LocalDate day, MessageRef message);
}
