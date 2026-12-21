package com.agentlab.repodesk.infrastructure.diagram;

import com.agentlab.repodesk.domain.answer.Diagram;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

record DiagramRows(List<List<Integer>> rows, List<Route> routes) {

  private static final int SWEEPS = 4;

  record Route(List<Integer> stops, boolean upwards, String label) {

    int first() {
      return stops.getFirst();
    }

    int last() {
      return stops.getLast();
    }
  }

  static DiagramRows of(Diagram diagram) {
    var downwards = downwards(diagram);
    var boxes = diagram.boxes().size();
    var rowOfBox = rowOfBox(downwards, boxes);
    var rows = new ArrayList<List<Integer>>();
    IntStream.rangeClosed(0, rowOfBox.stream().mapToInt(Integer::intValue).max().orElse(0))
        .forEach(_ -> rows.add(new ArrayList<>()));
    IntStream.range(0, boxes).forEach(box -> rows.get(rowOfBox.get(box)).add(box));
    var routes = new ArrayList<Route>();
    var nextStop = boxes;
    for (var arrow : downwards) {
      var stops = new ArrayList<Integer>();
      stops.add(arrow.first());
      for (var row = rowOfBox.get(arrow.first()) + 1; row < rowOfBox.get(arrow.last()); row++) {
        rows.get(row).add(nextStop);
        stops.add(nextStop++);
      }
      stops.add(arrow.last());
      routes.add(new Route(List.copyOf(stops), arrow.upwards(), arrow.label()));
    }
    untangle(rows, routes);
    return new DiagramRows(rows.stream().map(List::copyOf).toList(), List.copyOf(routes));
  }

  private static List<Route> downwards(Diagram diagram) {
    var below = new HashMap<Integer, Set<Integer>>();
    var arrows = new ArrayList<Route>();
    for (var arrow : diagram.arrows()) {
      var from = diagram.boxes().indexOf(arrow.from());
      var to = diagram.boxes().indexOf(arrow.to());
      var upwards = reaches(below, to, from);
      var top = upwards ? to : from;
      var bottom = upwards ? from : to;
      below.computeIfAbsent(top, _ -> new HashSet<>()).add(bottom);
      arrows.add(new Route(List.of(top, bottom), upwards, arrow.label()));
    }
    return arrows;
  }

  private static boolean reaches(Map<Integer, Set<Integer>> below, int from, int to) {
    return from == to
        || below.getOrDefault(from, Set.of()).stream().anyMatch(next -> reaches(below, next, to));
  }

  private static List<Integer> rowOfBox(List<Route> downwards, int boxes) {
    var rows = new int[boxes];
    for (var round = 0; round < boxes; round++) {
      for (var arrow : downwards) {
        rows[arrow.last()] = Math.max(rows[arrow.last()], rows[arrow.first()] + 1);
      }
    }
    return IntStream.of(rows).boxed().toList();
  }

  private static void untangle(List<List<Integer>> rows, List<Route> routes) {
    for (var sweep = 0; sweep < SWEEPS; sweep++) {
      for (var row = 1; row < rows.size(); row++) {
        sort(rows.get(row), rows.get(row - 1), routes);
      }
      for (var row = rows.size() - 2; row >= 0; row--) {
        sort(rows.get(row), rows.get(row + 1), routes);
      }
    }
  }

  private static void sort(List<Integer> row, List<Integer> next, List<Route> routes) {
    var places = new HashMap<Integer, Double>();
    for (var stop : row) {
      places.put(
          stop,
          routes.stream()
              .flatMap(route -> neighbours(route.stops(), stop).stream())
              .filter(next::contains)
              .mapToDouble(neighbour -> (next.indexOf(neighbour) + 0.5) / next.size())
              .average()
              .orElse((row.indexOf(stop) + 0.5) / row.size()));
    }
    row.sort(Comparator.comparingDouble(places::get));
  }

  private static List<Integer> neighbours(List<Integer> stops, int stop) {
    var at = stops.indexOf(stop);
    return at < 0
        ? List.of()
        : IntStream.of(at - 1, at + 1)
            .filter(index -> index >= 0 && index < stops.size())
            .mapToObj(stops::get)
            .toList();
  }
}
