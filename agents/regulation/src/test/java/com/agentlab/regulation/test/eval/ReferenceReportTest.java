package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.shopActWith;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import java.util.List;

import org.junit.jupiter.api.Test;

class ReferenceReportTest {

  @Test
  void shouldCountReferencesAndShowTheCheckByHand() {
    // given
    var act =
        shopActWith(
            List.of(
                reference(0, "Articles 1 and 5", new ToProvision(address("shop:1"))),
                reference(0, "Articles 1 and 5", new ToProvision(address("shop:5"))),
                reference(20, "this Title", new ToDivision("shop", "Title II")),
                reference(
                    40,
                    "Article 7 of Directive 2014/65/EU",
                    new ToOutsideAct("Directive 2014/65/EU", "Article 7")),
                reference(80, "Annex V", new ToAnnex("Annex V")),
                reference(99, "Article 5 | thereof", new NotUnderstood())),
            List.of(new DefinedTerm("PL", address("shop:2(1)"))));
    var check =
        new ReferenceCheck(
            7,
            "a tester",
            List.of(
                new CheckedReference(
                    "shop:4(1)", 13, "Article 5", List.of("shop:1", "shop:5"), List.of()),
                new CheckedReference("shop:4(1)", 99, "Article 5", List.of("shop:5"), List.of()),
                new CheckedReference(
                    "shop:4(1)", 20, "this Title", List.of("Title II"), List.of("Title I")),
                new CheckedReference(
                    "shop:4(1)", 300, "Article 9", List.of("nothing"), List.of())));

    // when
    var text = new ReferenceReport(List.of(act), check).asMarkdown();

    // then
    assertThat(text)
        .isEqualTo(
            """
            # What the law's references lead to

            Written by `./gradlew :agents:regulation:referenceReport`, which is free and needs neither a key nor Docker. Do not edit it by hand: a unit test compares it with a fresh one.

            A reference is one place in a provision's own text that names another provision, a title, a chapter or an annex. A list or a range is one reference, however many provisions it leads to.

            ## In total

            | Act | References | To provisions | To a title or chapter | Into another act | To an annex | Not understood | Defined terms |
            |---|---|---|---|---|---|---|---|
            | The shop act | 5 | 1 | 1 | 1 | 1 | 1 | 1 |

            ## Not understood

            These lead nowhere. The reader reports what it cannot read whole and does not guess.

            | Provision | Text |
            |---|---|
            | shop:4(1) | Article 5 \\| thereof |

            ## Checked by hand

            4 mentions, drawn at random (seed 7) from the act's text and not from what the reader found, were checked by a tester. Of these, 2 were right at the first reading and 3 are right now.

            | Provision | Words drawn | What it names | What the reader made of it | Right |
            |---|---|---|---|---|
            | shop:4(1) | Article 5 | shop:1; shop:5 | shop:1; shop:5 | yes |
            | shop:4(1) | Article 5 | shop:5 | not understood | no |
            | shop:4(1) | this Title | Title II | Title II | yes, first read as Title I |
            | shop:4(1) | Article 9 | nothing | nothing | yes |
            """);
  }

  private static Reference reference(int position, String text, ReferenceTarget target) {
    return new Reference(address("shop:4(1)"), position, text, target);
  }

  private static ProvisionAddress address(String address) {
    return ProvisionAddress.parse(address);
  }
}
