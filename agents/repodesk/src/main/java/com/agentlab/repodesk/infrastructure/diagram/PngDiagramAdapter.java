package com.agentlab.repodesk.infrastructure.diagram;

import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.channel.DiagramDrawer;
import com.agentlab.repodesk.infrastructure.diagram.DiagramLayout.Box;
import com.agentlab.repodesk.infrastructure.diagram.DiagramLayout.Line;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;

import org.springframework.stereotype.Component;

@Component
public class PngDiagramAdapter implements DiagramDrawer {

  static final int SCALE = 2;

  private static final Color PAPER = Color.WHITE;
  private static final Color INK = new Color(0x1d1c1d);
  private static final Color EDGE = new Color(0x3b6ea5);
  private static final Color FILL = new Color(0xeaf2fb);
  private static final float STROKE = 1.6f;
  private static final double CORNER = 12;
  private static final double HEAD = 10;
  private static final double HEAD_ANGLE = 0.45;
  private static final double NAME_BASELINE = 15;
  private static final double LABEL_BASELINE = 13;

  @Override
  public byte[] png(Diagram diagram) {
    diagram.words().stream()
        .filter(word -> DiagramLayout.NAME_FONT.canDisplayUpTo(word) >= 0)
        .findFirst()
        .ifPresent(_ -> {
          throw new UnsupportedOperationException("The font lacks a letter of the diagram");
        });
    var layout = DiagramLayout.of(diagram);
    var image =
        new BufferedImage(
            layout.width() * SCALE, layout.height() * SCALE, BufferedImage.TYPE_INT_RGB);
    var graphics = image.createGraphics();
    try {
      graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      graphics.setRenderingHint(
          RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      graphics.setColor(PAPER);
      graphics.fillRect(0, 0, image.getWidth(), image.getHeight());
      graphics.scale(SCALE, SCALE);
      graphics.setStroke(new BasicStroke(STROKE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
      layout.lines().forEach(line -> drawLine(graphics, line));
      layout.boxes().forEach(box -> drawBox(graphics, box));
      layout.lines().forEach(line -> drawLabel(graphics, line));
    } finally {
      graphics.dispose();
    }
    return encoded(image);
  }

  private static void drawLine(Graphics2D graphics, Line line) {
    var points = line.points();
    var path = new Path2D.Double();
    path.moveTo(points.getFirst().getX(), points.getFirst().getY());
    points.stream().skip(1).forEach(point -> path.lineTo(point.getX(), point.getY()));
    graphics.setColor(EDGE);
    graphics.draw(path);
    graphics.fill(head(points.get(points.size() - 2), points.getLast()));
  }

  private static Path2D head(Point2D from, Point2D tip) {
    var angle = Math.atan2(tip.getY() - from.getY(), tip.getX() - from.getX());
    var head = new Path2D.Double();
    head.moveTo(tip.getX(), tip.getY());
    head.lineTo(
        tip.getX() - HEAD * Math.cos(angle + HEAD_ANGLE),
        tip.getY() - HEAD * Math.sin(angle + HEAD_ANGLE));
    head.lineTo(
        tip.getX() - HEAD * Math.cos(angle - HEAD_ANGLE),
        tip.getY() - HEAD * Math.sin(angle - HEAD_ANGLE));
    head.closePath();
    return head;
  }

  private static void drawBox(Graphics2D graphics, Box box) {
    var area = box.area();
    var shape =
        new RoundRectangle2D.Double(
            area.getX(), area.getY(), area.getWidth(), area.getHeight(), CORNER, CORNER);
    graphics.setColor(FILL);
    graphics.fill(shape);
    graphics.setColor(EDGE);
    graphics.draw(shape);
    graphics.setColor(INK);
    graphics.setFont(DiagramLayout.NAME_FONT);
    var top = area.getCenterY() - box.name().size() * DiagramLayout.LINE_HEIGHT / 2.0;
    for (var line : box.name()) {
      var width = DiagramLayout.textWidth(line, DiagramLayout.NAME_FONT);
      graphics.drawString(
          line, (float) (area.getCenterX() - width / 2), (float) (top + NAME_BASELINE));
      top += DiagramLayout.LINE_HEIGHT;
    }
  }

  private static void drawLabel(Graphics2D graphics, Line line) {
    if (line.label().isEmpty()) {
      return;
    }
    var area = line.labelArea();
    graphics.setColor(PAPER);
    graphics.fill(area);
    graphics.setColor(INK);
    graphics.setFont(DiagramLayout.LABEL_FONT);
    var width = DiagramLayout.textWidth(line.label(), DiagramLayout.LABEL_FONT);
    graphics.drawString(
        line.label(),
        (float) (area.getCenterX() - width / 2),
        (float) (area.getY() + LABEL_BASELINE));
  }

  private static byte[] encoded(BufferedImage image) {
    var bytes = new ByteArrayOutputStream();
    try (var output = new MemoryCacheImageOutputStream(bytes)) {
      if (!ImageIO.write(image, "png", output)) {
        throw new IllegalStateException("Java has no PNG writer");
      }
    } catch (IOException failure) {
      throw new UncheckedIOException(failure);
    }
    return bytes.toByteArray();
  }
}
