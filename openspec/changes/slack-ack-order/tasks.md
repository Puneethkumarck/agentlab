## 1. The stand-in's log

- [x] 1.1 Integration test first: an acknowledgement sent before a call is logged first although the WebSocket thread is held; a call made before the acknowledgement is logged first; a connection that closes without an answer does not hold a call
- [x] 1.2 Ping and wait before a Web API call is logged
- [x] 1.3 Show that an agent that calls before it acknowledges fails the business tests (a temporary change, not committed)
- [x] 1.4 Business test: the agent acknowledges before it hands the work over
