package com.agentlab.repodesk.domain.channel;

import java.util.Optional;

public interface Offers {

  void open(MessageRef message);

  Optional<MessageRef> take(String channel, String timestamp);
}
