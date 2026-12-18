package com.agentlab.platform.test.shape;

import static lombok.AccessLevel.PRIVATE;

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import lombok.NoArgsConstructor;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

@NoArgsConstructor(access = PRIVATE)
public final class TestSourceShape {

  private static final Set<String> TEST_ANNOTATIONS =
      Set.of("Test", "ParameterizedTest", "RepeatedTest", "TestFactory", "TestTemplate");

  private static final Set<String> EXCEPTION_ASSERTIONS =
      Set.of(
          "assertThatThrownBy",
          "assertThatCode",
          "assertThatExceptionOfType",
          "assertThatNoException",
          "catchThrowable",
          "catchThrowableOfType",
          "assertThatIllegalArgumentException",
          "assertThatIllegalStateException",
          "assertThatNullPointerException",
          "assertThatIOException");

  private static final String RULE_FIXTURES = "com/agentlab/fixtures/";

  public static List<String> violations(Collection<Path> sourceRoots) {
    var violations = new ArrayList<String>();
    for (var root : sourceRoots) {
      if (!Files.isDirectory(root)) {
        continue;
      }
      try (Stream<Path> files = Files.walk(root)) {
        for (var file : files.filter(f -> f.toString().endsWith(".java")).sorted().toList()) {
          var name = root.relativize(file).toString().replace('\\', '/');
          if (!name.startsWith(RULE_FIXTURES)) {
            violations.addAll(violations(name, Files.readString(file)));
          }
        }
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    return violations;
  }

  public static List<String> violations(String fileName, String source) {
    var file =
        new SimpleJavaFileObject(URI.create("string:///" + fileName), JavaFileObject.Kind.SOURCE) {
          @Override
          public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return source;
          }
        };
    var task =
        (JavacTask)
            ToolProvider.getSystemJavaCompiler()
                .getTask(null, null, diagnostic -> {}, List.of("-proc:none"), null, List.of(file));
    var positions = Trees.instance(task).getSourcePositions();
    var lines = source.lines().map(String::strip).toList();
    var violations = new ArrayList<String>();
    try {
      for (var unit : task.parse()) {
        new TestScanner(fileName, unit, positions, lines, violations).scan(unit, null);
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return violations;
  }

  private static final class TestScanner extends TreeScanner<Void, Void> {

    private final String fileName;
    private final CompilationUnitTree unit;
    private final SourcePositions positions;
    private final List<String> lines;
    private final List<String> violations;

    TestScanner(
        String fileName,
        CompilationUnitTree unit,
        SourcePositions positions,
        List<String> lines,
        List<String> violations) {
      this.fileName = fileName;
      this.unit = unit;
      this.positions = positions;
      this.lines = lines;
      this.violations = violations;
    }

    @Override
    public Void visitMethod(MethodTree method, Void unused) {
      if (method.getBody() != null && isTest(method)) {
        check(method, method.getBody());
      }
      return super.visitMethod(method, unused);
    }

    private static boolean isTest(MethodTree method) {
      return method.getModifiers().getAnnotations().stream()
          .map(annotation -> annotation.getAnnotationType().toString())
          .map(type -> type.substring(type.lastIndexOf('.') + 1))
          .anyMatch(TEST_ANNOTATIONS::contains);
    }

    private void check(MethodTree method, BlockTree body) {
      var name = method.getName().toString();
      var first = startLine(body);
      var last = endLine(body);
      var whens = markerLines(first, last, Set.of("// when"));
      var thens = markerLines(first, last, Set.of("// then"));
      var whenThens = markerLines(first, last, Set.of("// when/then", "// when / then"));
      var marked =
          !whenThens.isEmpty()
              || (!whens.isEmpty() && thens.stream().anyMatch(then -> then > whens.getFirst()));
      if (!marked) {
        report(first, name, "needs // when and // then, or // when/then");
      }
      var markers = new ArrayList<Integer>();
      markers.addAll(whens);
      markers.addAll(thens);
      markers.addAll(whenThens);
      var exceptionAssertions = callsOf(body, EXCEPTION_ASSERTIONS);
      for (var whenThen : whenThens) {
        var end =
            markers.stream().filter(line -> line > whenThen).min(Integer::compare).orElse(last);
        if (exceptionAssertions.stream().noneMatch(line -> line > whenThen && line <= end)) {
          report(whenThen, name, "// when/then is for exception tests; use // when and // then");
        }
      }
      for (var thrown : callsOf(body, Set.of("assertThatThrownBy"))) {
        var nearestWhenThen =
            whenThens.stream().filter(line -> line < thrown).max(Integer::compare);
        var nearestOther =
            Stream.concat(whens.stream(), thens.stream())
                .filter(line -> line < thrown)
                .max(Integer::compare);
        if (nearestWhenThen.isEmpty()
            || (nearestOther.isPresent() && nearestOther.get() > nearestWhenThen.get())) {
          report(thrown, name, "assertThatThrownBy belongs under // when/then");
        }
      }
      for (var when : whens) {
        var block = innermostBlockAround(body, when);
        var next =
            markers.stream().filter(line -> line > when).min(Integer::compare).orElse(last + 1);
        var bound = Math.min(next, endLine(block));
        var statements =
            block.getStatements().stream()
                .map(this::startLine)
                .filter(line -> line > when && line < bound)
                .count();
        if (statements != 1) {
          report(when, name, "// when holds " + statements + " statements, not one");
        }
      }
    }

    private List<Integer> markerLines(int first, int last, Set<String> markers) {
      var found = new ArrayList<Integer>();
      for (var line = first; line <= last; line++) {
        if (markers.contains(lines.get(line - 1))) {
          found.add(line);
        }
      }
      return found;
    }

    private List<Integer> callsOf(Tree body, Set<String> methodNames) {
      var found = new ArrayList<Integer>();
      new TreeScanner<Void, Void>() {
        @Override
        public Void visitMethodInvocation(MethodInvocationTree call, Void unused) {
          var select = call.getMethodSelect();
          var called =
              switch (select) {
                case IdentifierTree identifier -> identifier.getName().toString();
                case MemberSelectTree member -> member.getIdentifier().toString();
                default -> "";
              };
          if (methodNames.contains(called)) {
            found.add(startLine(call));
          }
          return super.visitMethodInvocation(call, unused);
        }
      }.scan(body, null);
      return found;
    }

    private BlockTree innermostBlockAround(BlockTree body, int line) {
      var blocks = new ArrayList<BlockTree>();
      new TreeScanner<Void, Void>() {
        @Override
        public Void visitBlock(BlockTree block, Void unused) {
          if (startLine(block) < line && line <= endLine(block)) {
            blocks.add(block);
          }
          return super.visitBlock(block, unused);
        }
      }.scan(body, null);
      return blocks.stream()
          .max(Comparator.comparingLong(block -> positions.getStartPosition(unit, block)))
          .orElse(body);
    }

    private int startLine(Tree tree) {
      return (int) unit.getLineMap().getLineNumber(positions.getStartPosition(unit, tree));
    }

    private int endLine(Tree tree) {
      return (int) unit.getLineMap().getLineNumber(positions.getEndPosition(unit, tree));
    }

    private void report(int line, String method, String message) {
      violations.add(fileName + ":" + line + " " + method + ": " + message);
    }
  }
}
