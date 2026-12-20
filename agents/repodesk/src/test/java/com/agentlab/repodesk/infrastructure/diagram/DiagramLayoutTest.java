package com.agentlab.repodesk.infrastructure.diagram;

import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.DIAGRAM;
import static com.agentlab.repodesk.test.fixtures.AnswerFixtures.diagram;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.answer.Diagram.Arrow;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class DiagramLayoutTest {

  static Stream<Diagram> diagrams() {
    var names = IntStream.rangeClosed(1, 8).mapToObj(box -> box + " of eight long names").toList();
    return Stream.of(
        DIAGRAM,
        diagram(List.of("A", "B"), Arrow.of("A", "B", "y".repeat(20))),
        diagram(List.of("A", "B"), Arrow.of("A", "B", "asks"), Arrow.of("B", "A", "answers")),
        diagram(
            List.of("A", "B", "C"),
            Arrow.of("A", "B", ""),
            Arrow.of("B", "C", ""),
            Arrow.of("A", "C", "at once")),
        diagram(
            List.of("A", "B", "C"),
            Arrow.of("A", "B", ""),
            Arrow.of("B", "C", ""),
            Arrow.of("C", "A", "again")),
        diagram(
            List.of("Slack", "The delivery table in Postgres", "Screening", "Model"),
            Arrow.of("Slack", "Model", "asks"),
            Arrow.of("Screening", "Slack", "asks"),
            Arrow.of("Screening", "The delivery table in Postgres", "asks"),
            Arrow.of("Screening", "Model", "asks")),
        Diagram.of(
            names,
            IntStream.range(1, 8)
                .mapToObj(box -> Arrow.of(names.get(box), names.getFirst(), "y".repeat(20)))
                .toList()),
        Diagram.of(
            names,
            IntStream.range(1, 8)
                .mapToObj(box -> Arrow.of(names.getFirst(), names.get(box), "to " + box))
                .toList()),
        Diagram.of(
            names,
            IntStream.range(0, 7)
                .mapToObj(box -> Arrow.of(names.get(box), names.get(box + 1), "then"))
                .toList()));
  }

  @ParameterizedTest
  @MethodSource("diagrams")
  void shouldKeepBoxesApartAndEverythingOnThePicture(Diagram diagram) {
    // when
    var layout = DiagramLayout.of(diagram);

    // then
    var areas = layout.boxes().stream().map(DiagramLayout.Box::area).toList();
    var picture = new Rectangle2D.Double(0, 0, layout.width(), layout.height());
    assertThat(areas)
        .hasSameSizeAs(diagram.boxes())
        .allMatch(picture::contains)
        .allMatch(area -> areas.stream().filter(area::intersects).count() == 1);
    assertThat(layout.lines())
        .hasSameSizeAs(diagram.arrows())
        .allMatch(line -> line.points().stream().allMatch(picture::contains))
        .allMatch(line -> line.label().isEmpty() || picture.contains(line.labelArea()));
  }

  @ParameterizedTest
  @MethodSource("diagrams")
  void shouldKeepLabelsOffBoxesAndOffEachOther(Diagram diagram) {
    // when
    var layout = DiagramLayout.of(diagram);

    // then
    var labels =
        layout.lines().stream()
            .filter(line -> !line.label().isEmpty())
            .map(DiagramLayout.Line::labelArea)
            .toList();
    assertThat(labels)
        .allMatch(label -> labels.stream().filter(label::intersects).count() == 1)
        .allMatch(label -> layout.boxes().stream().noneMatch(box -> box.area().intersects(label)));
  }

  @ParameterizedTest
  @MethodSource("diagrams")
  void shouldRunEachArrowFromItsBoxToItsBoxAndThroughNoOther(Diagram diagram) {
    // when
    var layout = DiagramLayout.of(diagram);

    // then
    var areas = layout.boxes().stream().map(DiagramLayout.Box::area).toList();
    assertThat(IntStream.range(0, diagram.arrows().size()).boxed())
        .allSatisfy(index -> {
          var arrow = diagram.arrows().get(index);
          var points = layout.lines().get(index).points();
          var from = areas.get(diagram.boxes().indexOf(arrow.from()));
          var to = areas.get(diagram.boxes().indexOf(arrow.to()));
          assertThat(from.outcode(points.getFirst()) & ~Rectangle2D.OUT_BOTTOM).isZero();
          assertThat(points.getFirst().getY()).isIn(from.getMinY(), from.getMaxY());
          assertThat(points.getLast().getY()).isIn(to.getMinY(), to.getMaxY());
          assertThat(points.getLast().getX()).isBetween(to.getMinX(), to.getMaxX());
          assertThat(areas)
              .filteredOn(area -> area != from && area != to)
              .noneMatch(area ->
                  IntStream.range(1, points.size())
                      .anyMatch(next ->
                          area.intersectsLine(
                              points.get(next - 1).getX(),
                              points.get(next - 1).getY(),
                              points.get(next).getX(),
                              points.get(next).getY())));
        });
  }

  @Test
  void shouldDrawTwoArrowsBetweenTheSameBoxesBesideEachOther() {
    // given
    var diagram =
        diagram(List.of("A", "B"), Arrow.of("A", "B", "asks"), Arrow.of("B", "A", "answers"));

    // when
    var lines = DiagramLayout.of(diagram).lines();

    // then
    var down = lines.getFirst();
    var up = lines.getLast();
    assertThat(down.points().getFirst().getX()).isNotEqualTo(up.points().getLast().getX());
    assertThat(down.points().getLast().getY()).isGreaterThan(down.points().getFirst().getY());
    assertThat(up.points().getLast().getY()).isLessThan(up.points().getFirst().getY());
    assertThat(down.labelArea().intersects(up.labelArea())).isFalse();
  }

  @Test
  void shouldBreakALongNameBetweenItsWords() {
    // given
    var diagram =
        diagram(
            List.of("The Grafana stack for traces", "B"),
            Arrow.of("The Grafana stack for traces", "B", ""));

    // when
    var name = DiagramLayout.of(diagram).boxes().getFirst().name();

    // then
    assertThat(name).hasSizeGreaterThan(1);
    assertThat(String.join(" ", name)).isEqualTo("The Grafana stack for traces");
  }
}
