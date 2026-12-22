package com.agentlab.coach.infrastructure.course;

import static com.agentlab.coach.test.fixtures.CourseFixtures.kiteCourse;
import static com.agentlab.coach.test.fixtures.CourseFixtures.replaceInFile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.application.config.CourseProperties;
import com.agentlab.coach.domain.exceptions.CourseMalformedException;
import com.agentlab.coach.domain.exceptions.CourseUnreadableException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;

class CourseFileAdapterTest {

  private static final Path KITES = Path.of("src/testFixtures/course/kites.yaml");

  private final CourseFileMapper mapper = Mappers.getMapper(CourseFileMapper.class);

  @TempDir private Path folder;
  private Path file;

  @BeforeEach
  void copyTheKiteCourse() throws IOException {
    file = Files.copy(KITES, folder.resolve("copy.yaml"));
  }

  @Test
  void shouldReadTheWholeCourse() {
    // given
    var expected = kiteCourse();

    // when
    var course = new CourseFileAdapter(new CourseProperties(file), mapper).read();

    // then
    assertThat(course).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
    "needs: [wind], need: [wind]",
    "- With your back to the wind, '-'",
    "title: Launching, id: launch",
    "title: Flying a kite, '- title'"
  })
  void shouldRefuseAFileThatIsNotWrittenAsACourse(String text, String replacement)
      throws IOException {
    // given
    replaceInFile(file, text, replacement);

    // when
    var thrown =
        catchThrowable(() -> new CourseFileAdapter(new CourseProperties(file), mapper).read());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseUnreadableException.class)
        .hasMessageMatching("Could not read the course file .*copy\\.yaml, line \\d+: .+");
  }

  @ParameterizedTest
  @CsvSource({
    "'          - With your back to the wind', '', The question launch-stand has no key points",
    "'hint: Where does the wind come from?', '', The question launch-stand has no hint",
    "'title: Launching', '', The concept launch has no title"
  })
  void shouldNameTheConceptOrQuestionThatLacksSomething(
      String text, String replacement, String message) throws IOException {
    // given
    replaceInFile(file, text, replacement);

    // when
    var thrown =
        catchThrowable(() -> new CourseFileAdapter(new CourseProperties(file), mapper).read());

    // then
    assertThat(thrown).isInstanceOf(CourseMalformedException.class).hasMessage(message);
  }

  @Test
  void shouldRefuseAMissingFile() {
    // when
    var thrown =
        catchThrowable(() ->
            new CourseFileAdapter(new CourseProperties(folder.resolve("none.yaml")), mapper)
                .read());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseUnreadableException.class)
        .hasMessageContaining("none.yaml");
  }

  @Test
  void shouldRefuseACourseThatContradictsItself() throws IOException {
    // given
    replaceInFile(file, "needs: []", "needs: [launch]");

    // when
    var thrown =
        catchThrowable(() -> new CourseFileAdapter(new CourseProperties(file), mapper).read());

    // then
    assertThat(thrown)
        .isInstanceOf(CourseMalformedException.class)
        .hasMessage("Concepts need each other in a circle: wind -> launch -> wind");
  }
}
