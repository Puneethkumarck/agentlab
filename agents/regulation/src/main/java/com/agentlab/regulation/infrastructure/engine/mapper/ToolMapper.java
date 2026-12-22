package com.agentlab.regulation.infrastructure.engine.mapper;

import com.agentlab.regulation.domain.answer.Claim;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments.ClaimArguments;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.Above;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ToolMapper {

  @Mapping(target = "claims", source = "claims", defaultExpression = "java(java.util.List.of())")
  @Mapping(target = "missingPart", source = "notFound")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  default Claim toDomain(@Nullable ClaimArguments claim) {
    if (claim == null) {
      return new Claim("", List.of());
    }
    var citations =
        Objects.requireNonNullElse(claim.citations(), List.<@Nullable String>of()).stream()
            .map(citation -> Objects.requireNonNullElse(citation, ""))
            .toList();
    return new Claim(Objects.requireNonNullElse(claim.text(), ""), citations);
  }

  Above toAbove(HeldProvision provision);

  default String toText(ProvisionAddress address) {
    return address.toString();
  }
}
