package com.agentlab.repodesk.infrastructure.diagram;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.DIAGRAM;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.diagram;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.repodesk.domain.answer.Diagram.Arrow;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class PngDiagramAdapterTest {

  private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'};

  private final PngDiagramAdapter adapter = new PngDiagramAdapter();

  @Test
  void shouldDrawAPngOfTheSizeOfItsLayout() throws IOException {
    // given
    var layout = DiagramLayout.of(DIAGRAM);

    // when
    var png = adapter.png(DIAGRAM);

    // then
    assertThat(png).startsWith(PNG_SIGNATURE);
    var image = ImageIO.read(new ByteArrayInputStream(png));
    assertThat(image.getWidth()).isEqualTo(layout.width() * PngDiagramAdapter.SCALE);
    assertThat(image.getHeight()).isEqualTo(layout.height() * PngDiagramAdapter.SCALE);
  }

  @Test
  void shouldDrawMarkupAsItsCharacters() {
    // given
    var markup = diagram(List.of("<img src=x>", "B"), Arrow.of("<img src=x>", "B", "<b>"));
    var plain = diagram(List.of("", "B"), Arrow.of("", "B", ""));

    // when
    var png = adapter.png(markup);

    // then
    assertThat(png).startsWith(PNG_SIGNATURE).isNotEqualTo(adapter.png(plain));
    assertThat(DiagramLayout.of(markup).boxes().getFirst().name()).containsExactly("<img src=x>");
  }

  @Test
  void shouldRefuseLettersTheFontLacks() {
    // given
    var diagram = diagram(List.of("\uD801\uDDC0", "B"), Arrow.of("\uD801\uDDC0", "B", ""));

    // when/then
    assertThatThrownBy(() -> adapter.png(diagram))
        .isInstanceOf(UnsupportedOperationException.class);
  }
}
