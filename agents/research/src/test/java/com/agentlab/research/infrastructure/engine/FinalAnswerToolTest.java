package com.agentlab.research.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.research.infrastructure.engine.mapper.ToolMapperImpl;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.definition.ToolDefinition;

class FinalAnswerToolTest {

  @Test
  void shouldGiveModelTheSameToolDefinition() {
    // when
    var definition = new FinalAnswerTool(new ToolMapperImpl()).callback().getToolDefinition();

    // then
    assertThat(definition)
        .isEqualTo(
            ToolDefinition.builder()
                .name("final_answer")
                .description(
                    "Gives the final answer and ends the research. Call it after the other tools have"
                        + " fetched every fact the answer needs, citing the source numbers they"
                        + " returned. When any part of the question cannot be answered from tool"
                        + " results, give only notAnswerable naming that part. If it returns an error,"
                        + " fix what the error names and call it again.")
                .inputSchema(
                    """
                    {
                      "$schema" : "https://json-schema.org/draft/2020-12/schema",
                      "type" : "object",
                      "properties" : {
                        "answer" : {
                          "type" : "string",
                          "description" : "The answer to the question, in plain text"
                        },
                        "citations" : {
                          "description" : "The source numbers, from tool results, that support the answer",
                          "type" : "array",
                          "items" : {
                            "type" : "integer",
                            "format" : "int32"
                          }
                        },
                        "notAnswerable" : {
                          "type" : "string",
                          "description" : "Only when some part of the question cannot be answered from the tool results: that part, in a few words. Then leave answer and citations empty."
                        }
                      },
                      "additionalProperties" : false
                    }\
                    """)
                .build());
  }
}
