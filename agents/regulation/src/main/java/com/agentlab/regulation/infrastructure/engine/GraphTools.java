package com.agentlab.regulation.infrastructure.engine;

import com.agentlab.regulation.application.config.AnswerProperties;
import com.agentlab.regulation.domain.answer.Asking;
import com.agentlab.regulation.domain.answer.Followed;
import com.agentlab.regulation.domain.answer.Followed.FollowedProvision;
import com.agentlab.regulation.domain.answer.GraphLookup;
import com.agentlab.regulation.domain.answer.ShownText;
import com.agentlab.regulation.infrastructure.engine.mapper.ToolMapper;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GraphTools {

  private static final String NARROW =
      "%d more were left out. Follow from a smaller provision, such as one paragraph or point, to"
          + " narrow the list.";
  private static final String NOTHING = "No reference leads %s %s.";
  private static final String NOT_DEFINED_THERE =
      "The act you named does not define this term. Leave the act out to look in all of them, or"
          + " search for it.";
  private static final String NOT_DEFINED =
      "No act you may use defines this term. Look up a similar one, or search for it.";

  private final GraphLookup lookup;
  private final AnswerProperties properties;
  private final ToolMapper mapper;

  @Tool(
      name = "follow_references",
      description =
          "Follows the law's own references one step. Direction out gives what a provision and"
              + " everything inside it refer to; direction into gives the provisions that refer to"
              + " it, to something inside it, or to what it stands in, such as an exception"
              + " elsewhere that names its article. Texts come with the results where they fit.")
  public FollowToolResult followReferences(
      @ToolParam(
              required = false,
              description = "The address of the provision, such as act:12(3)(b)")
          @Nullable String address,
      @ToolParam(required = false, description = "out or into") @Nullable String direction,
      ToolContext context) {
    var followed = lookup.follow(address, direction, asking(context));
    var acts = AnswerRunContext.from(context).acts();
    var results =
        followed.provisions().stream()
            .map(shown -> mapper.toResult(shown, acts.pinpoint(shown.provision().address())))
            .toList();
    return mapper.toResult(followed, results, note(followed, address, direction));
  }

  @Tool(
      name = "look_up_term",
      description =
          "Gives the definition of a term, in every act you may use or in one of them. Use it when"
              + " a word may have a meaning of its own in the act.")
  public TermToolResult lookUpTerm(
      @ToolParam(required = false, description = "The term as the law writes it")
          @Nullable String term,
      @ToolParam(
              required = false,
              description = "The key of one act; leave it out to look in all of them")
          @Nullable String act,
      ToolContext context) {
    var found = lookup.lookUp(term, act, asking(context));
    var acts = AnswerRunContext.from(context).acts();
    var definitions =
        found.definitions().stream()
            .map(shown -> mapper.toResult(shown, acts.pinpoint(shown.provision().address())))
            .toList();
    return new TermToolResult(definitions, found.similar(), note(found.definitions(), act));
  }

  static @Nullable String note(
      Followed followed, @Nullable String address, @Nullable String direction) {
    if (followed.equals(Followed.NOTHING)) {
      return NOTHING.formatted("out".equals(direction) ? "out of" : "into", address);
    }
    var notes = new ArrayList<String>();
    if (!followed.more().isEmpty()
        || followed.provisions().stream().anyMatch(FollowedProvision::shortened)) {
      notes.add(ProvisionTools.READ_BEFORE_CITING);
    }
    if (followed.leftOut() > 0) {
      notes.add(NARROW.formatted(followed.leftOut()));
    }
    return notes.isEmpty() ? null : String.join(" ", notes);
  }

  private static @Nullable String note(List<ShownText> definitions, @Nullable String act) {
    if (definitions.isEmpty()) {
      return act == null || act.isBlank() ? NOT_DEFINED : NOT_DEFINED_THERE;
    }
    return definitions.stream().anyMatch(ShownText::shortened)
        ? ProvisionTools.READ_BEFORE_CITING
        : null;
  }

  private Asking asking(ToolContext context) {
    return AnswerRunContext.from(context).asking(properties.tools().sizes());
  }
}
