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

record DiagramLayout(List<Box> boxes, List<Line> lines, int width, int height) {

  static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
  static final Font LABEL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
  static final int LINE_HEIGHT = 20;

  private static final FontRenderContext FONTS = new FontRenderContext(null, true, true);
  private static final double PADDING = 14;
  private static final double MARGIN = 24;
  private static final double SIDE_GAP = 36;
  private static final double ROW_GAP = 74;
  private static final double STOP_WIDTH = 16;
  private static final double MAX_LINE_WIDTH = 150;
  private static final double LABEL_HEIGHT = 18;
  private static final double LABEL_PADDING = 4;
  private static final double[] LABEL_PLACES = {0.5, 0.35, 0.65, 0.25, 0.75};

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
    var top = MARGIN;
    for (var row : rows.rows()) {
      var height = row.stream().mapToDouble(stop -> size(stop, names).getHeight()).max().orElse(0);
      var left = MARGIN + (widest - width(row, names)) / 2;
      for (var stop : row) {
        var size = size(stop, names);
        var y = top + (height - size.getHeight()) / 2;
        areas.put(stop, new Rectangle2D.Double(left, y, size.getWidth(), size.getHeight()));
        left += size.getWidth() + SIDE_GAP;
      }
      top += height + ROW_GAP;
    }
    var width = widest + 2 * MARGIN;
    return new DiagramLayout(
        IntStream.range(0, names.size())
            .mapToObj(box -> new Box(names.get(box), area(areas, box)))
            .toList(),
        lines(rows.routes(), areas, width),
        (int) Math.ceil(width),
        (int) Math.ceil(top - ROW_GAP + MARGIN));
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

  private static Rectangle2D size(int stop, List<List<String>> names) {
    if (stop >= names.size()) {
      return new Rectangle2D.Double(0, 0, STOP_WIDTH, 0);
    }
    var name = names.get(stop);
    var text = name.stream().mapToDouble(line -> textWidth(line, NAME_FONT)).max().orElse(0);
    return new Rectangle2D.Double(
        0, 0, text + 2 * PADDING, name.size() * LINE_HEIGHT + 2 * PADDING);
  }

  private static double width(List<Integer> row, List<List<String>> names) {
    return row.stream().mapToDouble(stop -> size(stop, names).getWidth()).sum()
        + SIDE_GAP * (row.size() - 1);
  }

  private static Rectangle2D area(Map<Integer, Rectangle2D> areas, int stop) {
    return areas.getOrDefault(stop, new Rectangle2D.Double());
  }

  private static List<Line> lines(
      List<Route> routes, Map<Integer, Rectangle2D> areas, double width) {
    var lines = new ArrayList<Line>();
    for (var route : routes) {
      var points = new ArrayList<Point2D>();
      points.add(start(route, routes, areas));
      route.stops().subList(1, route.stops().size() - 1).stream()
          .map(stop -> area(areas, stop))
          .map(stop -> new Point2D.Double(stop.getCenterX(), stop.getCenterY()))
          .forEach(points::add);
      points.add(end(route, routes, areas));
      var taken = lines.stream().map(Line::labelArea).toList();
      lines.add(
          new Line(
              route.upwards() ? points.reversed() : points,
              route.label(),
              labelArea(route.label(), points, taken, width)));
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
      String label, List<Point2D> points, List<Rectangle2D> taken, double width) {
    if (label.isEmpty()) {
      return new Rectangle2D.Double();
    }
    var from = points.getFirst();
    var to = points.get(1);
    var labelWidth = labelWidth(label);
    var places =
        DoubleStream.of(LABEL_PLACES)
            .mapToObj(place -> {
              var x = from.getX() + place * (to.getX() - from.getX());
              var y = from.getY() + place * (to.getY() - from.getY());
              return (Rectangle2D)
                  new Rectangle2D.Double(
                      Math.clamp(x - labelWidth / 2, 0, width - labelWidth),
                      y - LABEL_HEIGHT / 2,
                      labelWidth,
                      LABEL_HEIGHT);
            })
            .toList();
    return places.stream()
        .filter(place -> taken.stream().noneMatch(place::intersects))
        .findFirst()
        .orElse(places.getFirst());
  }
}
