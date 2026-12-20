package com.agentlab.repodesk.infrastructure.diagram;

import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.infrastructure.diagram.DiagramRows.Route;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

record DiagramLayout(List<Box> boxes, List<Line> lines, int width, int height) {

  static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
  static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
  static final int LINE_HEIGHT = 20;

  private static final FontRenderContext FONTS = new FontRenderContext(null, true, true);
  private static final double PADDING = 14;
  private static final double MARGIN = 24;
  private static final double SIDE_GAP = 36;
  private static final double MIN_ROW_GAP = 74;
  private static final double STOP_WIDTH = 16;
  private static final double MAX_LINE_WIDTH = 150;
  private static final double LABEL_HEIGHT = 18;
  private static final double LABEL_PADDING = 4;
  private static final double LABEL_STEP = 20;
  private static final double LABEL_MARGIN = 7;

  record Box(List<String> name, Rectangle2D area) {}

  record Line(List<Point2D> points, String label, Rectangle2D labelArea) {}

  static DiagramLayout of(Diagram diagram) {
    var rows = DiagramRows.of(diagram);
    var names = diagram.boxes().stream().map(DiagramLayout::wrapped).toList();
    var widest =
        DoubleStream.concat(
                rows.rows().stream().mapToDouble(row -> width(row, names)),
                diagram.arrows().stream().mapToDouble(arrow -> labelWidth(arrow.label())))
            .max()
            .orElse(0);
    var areas = new HashMap<Integer, Rectangle2D>();
    var gaps = new ArrayList<Rectangle2D>();
    var top = MARGIN;
    for (var row : rows.rows()) {
      var height = row.stream().mapToDouble(stop -> height(stop, names)).max().orElse(0);
      var left = MARGIN + (widest - width(row, names)) / 2;
      for (var stop : row) {
        var width = width(stop, names);
        areas.put(stop, new Rectangle2D.Double(left, top, width, height));
        left += width + SIDE_GAP;
      }
      top += height;
      var gap = gap(row, rows.routes());
      gaps.add(new Rectangle2D.Double(0, top, widest + 2 * MARGIN, gap));
      top += gap;
    }
    var width = widest + 2 * MARGIN;
    return new DiagramLayout(
        IntStream.range(0, names.size())
            .mapToObj(box -> new Box(names.get(box), area(areas, box)))
            .toList(),
        lines(rows, areas, gaps),
        (int) Math.ceil(width),
        (int) Math.ceil(gaps.getLast().getY() + MARGIN));
  }

  static double textWidth(String text, Font font) {
    return font.getStringBounds(text, FONTS).getWidth();
  }

  private static double labelWidth(String label) {
    return textWidth(label, LABEL_FONT) + 2 * LABEL_PADDING;
  }

  private static List<String> wrapped(String name) {
    var lines = new ArrayList<String>();
    for (var word : name.split(" ")) {
      var longer = lines.isEmpty() ? word : lines.getLast() + " " + word;
      if (!lines.isEmpty() && textWidth(longer, NAME_FONT) <= MAX_LINE_WIDTH) {
        lines.set(lines.size() - 1, longer);
      } else {
        lines.add(word);
      }
    }
    return List.copyOf(lines);
  }

  private static double width(int stop, List<List<String>> names) {
    return stop >= names.size()
        ? STOP_WIDTH
        : names.get(stop).stream().mapToDouble(line -> textWidth(line, NAME_FONT)).max().orElse(0)
            + 2 * PADDING;
  }

  private static double height(int stop, List<List<String>> names) {
    return stop >= names.size() ? 0 : names.get(stop).size() * LINE_HEIGHT + 2 * PADDING;
  }

  private static double gap(List<Integer> row, List<Route> routes) {
    return Math.max(MIN_ROW_GAP, 2 * LABEL_MARGIN + LABEL_STEP * labelled(row, routes));
  }

  private static long labelled(List<Integer> row, List<Route> routes) {
    return routes.stream()
        .filter(route -> row.contains(route.first()) && !route.label().isEmpty())
        .count();
  }

  private static double width(List<Integer> row, List<List<String>> names) {
    return row.stream().mapToDouble(stop -> width(stop, names)).sum() + SIDE_GAP * (row.size() - 1);
  }

  private static Rectangle2D area(Map<Integer, Rectangle2D> areas, int stop) {
    return areas.getOrDefault(stop, new Rectangle2D.Double());
  }

  private static List<Line> lines(
      DiagramRows rows, Map<Integer, Rectangle2D> areas, List<Rectangle2D> gaps) {
    var lines = new ArrayList<Line>();
    for (var route : rows.routes()) {
      var points = new ArrayList<Point2D>();
      points.add(start(route, rows.routes(), areas));
      route.stops().subList(1, route.stops().size() - 1).stream()
          .map(stop -> area(areas, stop))
          .flatMap(stop ->
              Stream.of(
                  new Point2D.Double(stop.getCenterX(), stop.getMinY()),
                  new Point2D.Double(stop.getCenterX(), stop.getMaxY())))
          .forEach(points::add);
      points.add(end(route, rows.routes(), areas));
      var taken = lines.stream().map(Line::labelArea).toList();
      var row =
          IntStream.range(0, gaps.size())
              .filter(index -> rows.rows().get(index).contains(route.first()))
              .findFirst()
              .orElseThrow();
      lines.add(
          new Line(
              route.upwards() ? points.reversed() : points,
              route.label(),
              labelArea(route.label(), points, taken, gaps.get(row))));
    }
    return List.copyOf(lines);
  }

  private static Point2D start(Route route, List<Route> routes, Map<Integer, Rectangle2D> areas) {
    var leaving =
        routes.stream()
            .filter(other -> other.first() == route.first())
            .sorted(
                Comparator.comparingDouble(other -> area(areas, other.stops().get(1)).getCenterX()))
            .toList();
    var box = area(areas, route.first());
    return port(box, leaving.indexOf(route), leaving.size(), box.getMaxY());
  }

  private static Point2D end(Route route, List<Route> routes, Map<Integer, Rectangle2D> areas) {
    var arriving =
        routes.stream()
            .filter(other -> other.last() == route.last())
            .sorted(
                Comparator.comparingDouble(
                    other -> area(areas, other.stops().get(other.stops().size() - 2)).getCenterX()))
            .toList();
    var box = area(areas, route.last());
    return port(box, arriving.indexOf(route), arriving.size(), box.getMinY());
  }

  private static Point2D port(Rectangle2D box, int index, int count, double y) {
    return new Point2D.Double(box.getX() + box.getWidth() * (index + 1) / (count + 1), y);
  }

  private static Rectangle2D labelArea(
      String label, List<Point2D> points, List<Rectangle2D> taken, Rectangle2D gap) {
    if (label.isEmpty()) {
      return new Rectangle2D.Double();
    }
    var from = points.getFirst();
    var to = points.get(1);
    var width = labelWidth(label);
    var steps = (int) ((gap.getHeight() - 2 * LABEL_MARGIN) / LABEL_STEP);
    var first = gap.getCenterY() - steps * LABEL_STEP / 2;
    return IntStream.range(0, steps)
        .boxed()
        .sorted(Comparator.comparingInt(step -> Math.abs(2 * step - steps + 1)))
        .map(step -> first + step * LABEL_STEP + (LABEL_STEP - LABEL_HEIGHT) / 2)
        .map(y -> {
          var along = (y + LABEL_HEIGHT / 2 - from.getY()) / gap.getHeight();
          var x = from.getX() + along * (to.getX() - from.getX()) - width / 2;
          return (Rectangle2D)
              new Rectangle2D.Double(
                  Math.clamp(x, 0, gap.getWidth() - width), y, width, LABEL_HEIGHT);
        })
        .filter(place -> taken.stream().noneMatch(place::intersects))
        .findFirst()
        .orElseThrow();
  }
}
