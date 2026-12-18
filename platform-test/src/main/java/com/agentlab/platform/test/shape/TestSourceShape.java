package com.agentlab.platform.test.shape;

import static lombok.AccessLevel.PRIVATE;

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ExpressionStatementTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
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
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

@NoArgsConstructor(access = PRIVATE)
public final class TestSourceShape {

  private static final Set<String> TEST_ANNOTATIONS =
      Set.of("Test", "ParameterizedTest", "RepeatedTest", "TestFactory", "TestTemplate");

  private static final Pattern EXCEPTION_ASSERTION =
      Pattern.compile(
          "(assertThat|then)(ThrownBy|Code|NoException|ExceptionOfType|[A-Z][A-Za-z]*Exception)"
              + "|catch(Throwable|ThrowableOfType|[A-Z][A-Za-z]*Exception)");

  private static final Pattern ASSERTION_OR_VERIFICATION = Pattern.compile("(assert|then|catch).*");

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
      for (var whenThen : whenThens) {
        var section = statementsAfter(body, whenThen, markers, last);
        if (section.isEmpty()
            || !EXCEPTION_ASSERTION.matcher(rootCall(section.getFirst())).matches()) {
          report(whenThen, name, "// when/then is for exception tests; use // when and // then");
        } else if (section.stream()
            .skip(1)
            .anyMatch(
                statement -> !ASSERTION_OR_VERIFICATION.matcher(rootCall(statement)).matches())) {
          report(whenThen, name, "// when/then holds an action after its exception assertion");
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
        var statements = statementsAfter(body, when, markers, last).size();
        if (statements != 1) {
          report(when, name, "// when holds " + statements + " statements, not one");
        }
      }
    }

    private List<StatementTree> statementsAfter(
        BlockTree body, int marker, List<Integer> markers, int last) {
      var block = innermostBlockAround(body, marker);
      var next =
          markers.stream().filter(line -> line > marker).min(Integer::compare).orElse(last + 1);
      var bound = Math.min(next, endLine(block));
      var statements = new ArrayList<StatementTree>();
      for (var statement : block.getStatements()) {
        var line = startLine(statement);
        if (line > marker && line < bound) {
          statements.add(statement);
        }
      }
      return statements;
    }

    private static String rootCall(StatementTree statement) {
      ExpressionTree expression =
          switch (statement) {
            case ExpressionStatementTree expressionStatement -> expressionStatement.getExpression();
            case VariableTree variable -> variable.getInitializer();
            default -> null;
          };
      while (expression instanceof MethodInvocationTree call) {
        switch (call.getMethodSelect()) {
          case IdentifierTree identifier -> {
            return identifier.getName().toString();
          }
          case MemberSelectTree member
              when member.getExpression() instanceof MethodInvocationTree inner ->
              expression = inner;
          case MemberSelectTree member
              when member.getExpression() instanceof IdentifierTree qualifier
                  && Character.isUpperCase(qualifier.getName().charAt(0)) -> {
            return member.getIdentifier().toString();
          }
          default -> {
            return "";
          }
        }
      }
      return "";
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
