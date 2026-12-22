package com.agentlab.regulation.domain.answer;

import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;

import lombok.Builder;

import java.util.List;

@Builder(toBuilder = true)
public record Followed(
    List<FollowedProvision> provisions,
    List<ProvisionAddress> more,
    List<Division> divisions,
    List<ToOutsideAct> outsideActs,
    List<String> annexes,
    List<String> notRead,
    List<ProvisionAddress> outsideTheLimit,
    int leftOut) {

  public static final Followed NOTHING =
      new Followed(List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), 0);

  public Followed {
    provisions = List.copyOf(provisions);
    more = List.copyOf(more);
    divisions = List.copyOf(divisions);
    outsideActs = List.copyOf(outsideActs);
    annexes = List.copyOf(annexes);
    notRead = List.copyOf(notRead);
    outsideTheLimit = List.copyOf(outsideTheLimit);
  }

  public record FollowedProvision(
      HeldProvision provision, boolean shortened, List<Mention> mentions) {

    public FollowedProvision {
      mentions = List.copyOf(mentions);
    }
  }

  public record Mention(ProvisionAddress provision, String words) {}
}
