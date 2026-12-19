## Context

The acknowledgement goes over the WebSocket and the reaction over HTTP. The stand-in logs each on the thread that receives it.

## Decisions

1. **Ping, then log.** On a Web API call, the stand-in pings each open connection and waits for the pong before it writes the call to its log. Java-WebSocket answers a ping on its reading thread, through the same outgoing queue as every message, and the stand-in reads one connection on one thread. So the pong arrives after every acknowledgement sent before the call. The Slack client handles events on other threads, so the answer does not wait for the event being handled.
   - *Sort the log afterwards*: rejected, it would hide an agent that acknowledges late.
   - *Compare without order in the tests*: rejected by the issue.
2. **A closed connection is not waited for.** Closing releases the wait. A connection that stays open without a pong fails the call after 15 s.
3. **The order stays checked.** An agent that waits for the Web API's answer before it acknowledges is always caught, since the answer comes after the log entry. An agent that only starts the call on another thread and acknowledges at once was not reliably caught before, and is not now: the stand-in cannot see which came first.

## Risks

- One more round trip on the loopback for each logged call, well under a millisecond.
