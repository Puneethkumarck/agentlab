package com.agentlab.regulation.infrastructure.engine.mapper;

import com.agentlab.regulation.domain.answer.Claim;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.Followed;
import com.agentlab.regulation.domain.answer.Followed.FollowedProvision;
import com.agentlab.regulation.domain.answer.Followed.Mention;
import com.agentlab.regulation.domain.answer.ShownPart;
import com.agentlab.regulation.domain.answer.ShownProvision;
import com.agentlab.regulation.domain.answer.ShownText;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.regulation.infrastructure.engine.FinalAnswerArguments.ClaimArguments;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult.DivisionResult;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult.FollowedResult;
import com.agentlab.regulation.infrastructure.engine.FollowToolResult.NamedIn;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.Above;
import com.agentlab.regulation.infrastructure.engine.ReadToolResult.OtherPart;
import com.agentlab.regulation.infrastructure.engine.SearchToolResult.Found;
import com.agentlab.regulation.infrastructure.engine.WrittenAnswer;
import com.agentlab.regulation.infrastructure.engine.WrittenAnswer.WrittenClaim;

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

  @Mapping(target = "claims", source = "claims", defaultExpression = "java(java.util.List.of())")
  @Mapping(target = "missingPart", source = "notFound", qualifiedByName = "blankAsMissing")
  @Mapping(target = "outsideAct", source = "outsideAct", qualifiedByName = "blankAsMissing")
  FinalAnswer toDomain(WrittenAnswer answer);

  @Mapping(target = ".", source = "result")
  Found toResult(ShownProvision shown);

  @Mapping(target = "address", source = "shown.provision.address")
  @Mapping(target = "articleTitle", source = "shown.provision.articleTitle")
  @Mapping(target = "part", source = "shown.number")
  @Mapping(target = "text", expression = "java(shown.text())")
  @Mapping(target = "otherParts", source = "shown")
  ReadToolResult toResult(ShownPart shown, String pinpoint, @Nullable String note);

  @Mapping(target = "address", source = "shown.provision.address")
  @Mapping(target = "articleTitle", source = "shown.provision.articleTitle")
  @Mapping(target = "text", source = "shown.provision.text")
  Found toResult(ShownText shown, String pinpoint);

  @Mapping(target = "address", source = "shown.provision.address")
  @Mapping(target = "articleTitle", source = "shown.provision.articleTitle")
  @Mapping(target = "text", source = "shown.provision.text")
  @Mapping(target = "namedIn", source = "shown.mentions")
  FollowedResult toResult(FollowedProvision shown, String pinpoint);

  @Mapping(target = "results", source = "results")
  @Mapping(target = "titlesAndChapters", source = "followed.divisions")
  @Mapping(target = "leftOut", source = "followed.leftOut", qualifiedByName = "zeroAsMissing")
  FollowToolResult toResult(Followed followed, List<FollowedResult> results, @Nullable String note);

  @Mapping(target = "address", source = "provision")
  NamedIn toNamedIn(Mention mention);

  @Mapping(target = "articles", source = "division")
  DivisionResult toResult(Division division);

  default List<String> toAddresses(Division division) {
    return division.articles().stream()
        .map(article -> ProvisionAddress.ofArticle(division.act(), article).toString())
        .toList();
  }

  @Named("zeroAsMissing")
  default @Nullable Integer zeroAsMissing(int count) {
    return count == 0 ? null : count;
  }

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
    return claim == null ? toClaim(null, null) : toClaim(claim.text(), claim.citations());
  }

  default Claim toDomain(@Nullable WrittenClaim claim) {
    return claim == null ? toClaim(null, null) : toClaim(claim.text(), claim.citations());
  }

  private static Claim toClaim(@Nullable String text, @Nullable List<@Nullable String> citations) {
    return new Claim(
        Objects.requireNonNullElse(text, ""),
        Objects.requireNonNullElse(citations, List.<@Nullable String>of()).stream()
            .map(citation -> Objects.requireNonNullElse(citation, ""))
            .toList());
  }

  default String toText(ProvisionAddress address) {
    return address.toString();
  }

  @Named("blankAsMissing")
  default @Nullable String blankAsMissing(@Nullable String text) {
    return text == null || text.isBlank() ? null : text.strip();
  }
}
