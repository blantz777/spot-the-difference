/*
 * Copyright (C) 2026 Brian Lantz
 *
 * This program is free software: you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation, either version 3 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A
 * PARTICULAR PURPOSE. See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 */
package net.blantz.spotdifference;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class SpotTheDifferenceApplicationTest {

  @TempDir static Path puzzles;

  @DynamicPropertySource
  static void props(final DynamicPropertyRegistry registry) {
    registry.add("cluster.config", () -> "/nonexistent/cluster.properties");
    registry.add("spot-the-difference.puzzles-dir", puzzles::toString);
    // No puzzle of the day is painted while the tests run.
    registry.add("spot-the-difference.daily-first-check-ms", () -> "86400000");
  }

  @Autowired private PuzzleController controller;
  @Autowired private SpotTheDifferenceProperties props;

  @Test
  void startsWithTheScenesAndNoPuzzles() {
    final MockHttpServletRequest request = new MockHttpServletRequest();
    assertThat(controller.choices(request)).containsKeys("scenes", "levels");
    assertThat(controller.puzzles(request)).isEmpty();
    assertThat(controller.today(request)).containsEntry("stage", "NONE");
    assertThat(controller.puzzle("nope", request).getStatusCode().value()).isEqualTo(404);
  }

  @Test
  void thePictureUrlComesFromTheClusterKeys() {
    assertThat(props.artUrl()).isEqualTo("http://defiant.blantz.net:8080/v1/images/art");
    assertThat(props.width()).isEqualTo(1024);
    assertThat(props.height()).isEqualTo(768);
    assertThat(props.dailyKept()).isEqualTo(60);
    assertThat(props.maxPuzzles()).isEqualTo(40);
    assertThat(props.maxWaiting()).isEqualTo(4);
    assertThat(props.artTimeoutSeconds()).isEqualTo(900);
  }
}
