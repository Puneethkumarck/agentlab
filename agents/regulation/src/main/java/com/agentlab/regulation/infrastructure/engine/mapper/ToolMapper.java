package com.agentlab.regulation.infrastructure.engine.mapper;

import com.agentlab.regulation.domain.answer.Claim;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.ShownPart;
import com.agentlab.regulation.domain.answer.ShownProvision;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments.ClaimArguments;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.Above;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.OtherPart;
import com.agentlab.regulation.infrastructure.engine.SearchToolResult.Found;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface ToolMapper {

  @Mapping(target = "claims", source = "claims", defaultExpression = "java(java.util.List.of())")
  @Mapping(target = "missingPart", source = "notFound", qualifiedByName = "blankAsMissing")
  @Mapping(target = "outsideAct", source = "outsideAct", qualifiedByName = "blankAsMissing")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  @Mapping(target = ".", source = "result")
  Found toResult(ShownProvision shown);

  @Mapping(target = "address", source = "shown.provision.address")
  @Mapping(target = "articleTitle", source = "shown.provision.articleTitle")
  @Mapping(target = "part", source = "shown.number")
  @Mapping(target = "text", expression = "java(shown.text())")
  @Mapping(target = "otherParts", source = "shown")
  ReadToolResult toResult(ShownPart shown, String pinpoint, @Nullable String note);

  Above toAbove(HeldProvision provision);

  default List<OtherPart> toOtherParts(ShownPart shown) {
    var parts = shown.parts();
    return IntStream.rangeClosed(1, parts.size())
        .filter(number -> number != shown.number())
        .mapToObj(number ->
            new OtherPart(
                number, parts.get(number - 1).holds().stream().map(this::toText).toList()))
        .toList();
  }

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

  default String toText(ProvisionAddress address) {
    return address.toString();
  }

  @Named("blankAsMissing")
  default @Nullable String blankAsMissing(@Nullable String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }
}
