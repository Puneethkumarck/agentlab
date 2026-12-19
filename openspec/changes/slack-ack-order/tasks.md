## 1. The stand-in's log

- [ ] 1.1 Integration test first: an acknowledgement sent before a call is logged first although the WebSocket thread is held; a call made before the acknowledgement is logged first; a connection that closes without an answer does not hold a call
- [ ] 1.2 Ping and wait before a Web API call is logged
- [ ] 1.3 Show that an agent that calls before it acknowledges fails the business tests (a temporary change, not committed)
