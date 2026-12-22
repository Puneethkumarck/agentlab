package com.agentlab.regulation.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.regulation.domain.answer.Claim;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments.ClaimArguments;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

class ToolMapperTest {

  private final ToolMapper mapper = Mappers.getMapper(ToolMapper.class);

  @ParameterizedTest
  @MethodSource
  void shouldTakeWhatTheModelLeftOutAsEmpty(FinalAnswerArguments arguments, FinalAnswer expected) {
    // when
    var answer = mapper.toDomain(arguments);

    // then
    assertThat(answer).isEqualTo(expected);
  }

  static Stream<Arguments> shouldTakeWhatTheModelLeftOutAsEmpty() {
    var claims =
        Arrays.asList(
            null,
            new ClaimArguments(null, null),
            new ClaimArguments("Tested.", Arrays.asList(null, "lantern:1")));
    return Stream.of(
        arguments(
            new FinalAnswerArguments(null, "the fine", "the Bell Act"),
            new FinalAnswer(List.of(), "the fine", "the Bell Act")),
        arguments(
            new FinalAnswerArguments(List.of(), " ", ""), new FinalAnswer(List.of(), null, null)),
        arguments(
            new FinalAnswerArguments(claims, null, null),
            new FinalAnswer(
                List.of(
                    new Claim("", List.of()),
                    new Claim("", List.of()),
                    new Claim("Tested.", List.of("", "lantern:1"))),
                null,
                null)));
  }
}
