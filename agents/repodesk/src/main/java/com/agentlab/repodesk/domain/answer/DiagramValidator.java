package com.agentlab.repodesk.domain.answer;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.Diagram.Arrow;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class DiagramValidator {

  static final int MIN_BOXES = 2;
  static final int MAX_BOXES = 8;
  static final int MAX_NAME_CHARS = 30;
  static final int MAX_ARROWS = 10;
  static final int MAX_LABEL_CHARS = 20;

  static List<String> problems(Diagram diagram) {
    var problems = new ArrayList<String>();
    checkBoxes(diagram.boxes(), problems);
    checkArrows(diagram.arrows(), diagram.boxes(), problems);
    return problems;
  }

  private static void checkBoxes(List<String> boxes, List<String> problems) {
    if (boxes.size() < MIN_BOXES || boxes.size() > MAX_BOXES) {
      problems.add(
          "The diagram has %d boxes; give %d to %d".formatted(boxes.size(), MIN_BOXES, MAX_BOXES));
    }
    if (boxes.contains("") || new HashSet<>(boxes).size() < boxes.size()) {
      problems.add("Each box of the diagram needs a name of its own");
    }
    boxes.stream()
        .filter(box -> box.length() > MAX_NAME_CHARS)
        .map(box ->
            "The name of the box \"%s\" is longer than %d characters"
                .formatted(box, MAX_NAME_CHARS))
        .forEach(problems::add);
  }

  private static void checkArrows(List<Arrow> arrows, List<String> boxes, List<String> problems) {
    if (arrows.isEmpty() || arrows.size() > MAX_ARROWS) {
      problems.add("The diagram has %d arrows; give 1 to %d".formatted(arrows.size(), MAX_ARROWS));
    }
    arrows.stream()
        .flatMap(arrow -> Stream.of(arrow.from(), arrow.to()))
        .filter(name -> !boxes.contains(name))
        .distinct()
        .map("An arrow names the box \"%s\", which does not exist"::formatted)
        .forEach(problems::add);
    if (arrows.stream().anyMatch(arrow -> arrow.from().equals(arrow.to()))) {
      problems.add("An arrow of the diagram needs two different boxes");
    }
    if (arrows.stream().map(arrow -> List.of(arrow.from(), arrow.to())).distinct().count()
        < arrows.size()) {
      problems.add("Two arrows of the diagram join the same boxes in the same direction");
    }
    arrows.stream()
        .map(Arrow::label)
        .filter(label -> label.length() > MAX_LABEL_CHARS)
        .map(label ->
            "The label \"%s\" is longer than %d characters".formatted(label, MAX_LABEL_CHARS))
        .forEach(problems::add);
    boxes.stream()
        .filter(box ->
            arrows.stream().noneMatch(arrow -> box.equals(arrow.from()) || box.equals(arrow.to())))
        .map("The box \"%s\" has no arrow"::formatted)
        .forEach(problems::add);
  }
}
