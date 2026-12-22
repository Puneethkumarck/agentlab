package com.agentlab.coach.infrastructure.course;

import static com.agentlab.coach.test.fixtures.CourseFixtures.replaceInFile;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.coach.application.config.CourseProperties;
import com.agentlab.coach.domain.course.Concept;
import com.agentlab.coach.domain.course.Question;
import com.agentlab.coach.domain.exceptions.CourseMalformedException;
import com.agentlab.coach.domain.exceptions.CourseUnreadableException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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
  void shouldReadTheConceptsInTheirOrder() {
    // given
    var launch =
        Concept.builder()
            .id("launch")
            .title("Launching")
            .needs(List.of("wind"))
            .note("Stand with your back to the wind and let the line out slowly.")
            .questions(
                List.of(
                    Question.builder()
                        .id("launch-stand")
                        .text("How do you stand when you launch a kite?")
                        .keyPoints(List.of("With your back to the wind"))
                        .hint("Where does the wind come from?")
                        .build()))
            .build();

    // when
    var course = new CourseFileAdapter(new CourseProperties(file), mapper).read();

    // then
    assertThat(course.title()).isEqualTo("Flying a kite");
    assertThat(course.concepts()).extracting(Concept::id).containsExactly("wind", "launch");
    assertThat(course.concept("launch")).isEqualTo(launch);
  }

  @ParameterizedTest
  @CsvSource({
    "needs: [wind], need: [wind]",
    "needs: [wind], needs:",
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
        .hasMessageContaining("copy.yaml");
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
        .hasMessageContaining("wind -> launch -> wind");
  }
}
