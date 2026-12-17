# Research assistant

Agent 1 answers one factual question by looking things up in public sources (encyclopedia articles, weather, exchange rates) and says where each fact came from.

## Language

**Question**:
The one thing a user asks the research assistant to find out. Each question gets its own run, with no memory of earlier questions.
_Avoid_: query, prompt, request

**Research report**:
The research assistant's answer to a question, together with the sources it cites.
_Avoid_: response, result, output

**Source**:
One piece of evidence fetched during the run: a Wikipedia article, a weather reading for a place and time, or an exchange rate for a date, together with where and when it was fetched.
_Avoid_: reference, document, tool result

**Citation**:
A pointer from the answer text to one of the report's sources. A citation may only point to a source fetched during the same run.
_Avoid_: footnote, link

**Not found**:
The run outcome when any part of the question cannot be answered from the sources, including questions outside what the sources cover. It names the part that could not be answered.
_Avoid_: I don't know, no answer, partial answer
