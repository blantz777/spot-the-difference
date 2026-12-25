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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

class PuzzleControllerTest {

  private static final byte[] FIRST = {1, 2};
  private static final byte[] SECOND = {3, 4, 5};
  private static final String THIRD = "2f8fad5b-d9cb-469f-a165-70867728950e";

  @TempDir Path dir;

  private final PuzzleJobs jobs = mock(PuzzleJobs.class);
  private final Daily daily = mock(Daily.class);
  private final MockHttpServletRequest home = new MockHttpServletRequest();
  private final MockHttpServletRequest away = new MockHttpServletRequest();
  private PuzzleStore store;
  private PuzzleController controller;

  @BeforeEach
  void setUp() {
    // The owner asks from this machine itself (the mock's 127.0.0.1); through the reverse proxy a
    // request names who it came for.
    away.addHeader("X-Forwarded-For", "203.0.113.7");
    store = new PuzzleStore(dir);
    controller =
        new PuzzleController(
            jobs,
            store,
            Samples.props("http://x", dir.toString()),
            daily,
            Clock.fixed(Samples.NOW, ZoneOffset.UTC));
    when(jobs.get(any())).thenReturn(Optional.empty());
    when(daily.day()).thenReturn("2026-12-14");
    when(daily.today()).thenReturn(Optional.empty());
    when(daily.painting()).thenReturn(Optional.empty());
  }

  private ResponseEntity<Map<String, String>> make(
      final String scene, final String level, final String title) {
    return controller.make(new PuzzleController.Ask(scene, level, title), home);
  }

  private static void assertProblem(
      final ResponseEntity<Map<String, String>> res, final String say) {
    assertThat(res.getStatusCode().value()).isEqualTo(400);
    assertThat(res.getBody()).isEqualTo(Map.of("error", say));
  }

  @Test
  @SuppressWarnings("unchecked")
  void offersTheScenesTheLevelsAndWhetherYouMayMake() {
    final Map<String, Object> choices = controller.choices(home);
    assertThat(choices).containsOnlyKeys("scenes", "levels", "limits", "make");
    assertThat((List<Object>) choices.get("scenes"))
        .hasSize(38)
        .startsWith(Map.of("id", "farm", "label", "On the farm", "emoji", "🚜"));
    assertThat((List<Object>) choices.get("levels"))
        .containsExactly(
            Map.of(
                "id", "easy",
                "label", "Easy",
                "differences", 4,
                "hint", "Four differences, all easy to see."),
            Map.of(
                "id", "medium",
                "label", "Medium",
                "differences", 6,
                "hint", "Six differences, some of them small."),
            Map.of(
                "id", "hard",
                "label", "Hard",
                "differences", 8,
                "hint", "Eight differences, down to the smallest details."));
    assertThat(choices.get("limits")).isEqualTo(Map.of("title", 60));
    assertThat(choices.get("make")).isEqualTo(true);
    assertThat(controller.choices(away).get("make")).isEqualTo(false);
  }

  @Test
  void startsAPuzzleAskedForAtHome() {
    final ResponseEntity<Map<String, String>> res = make(" sea ", "hard", "  Our\tsea ");
    assertThat(res.getStatusCode().value()).isEqualTo(202);
    final String id = res.getBody().get("id");
    assertThat(id).matches("[0-9a-f-]{36}");
    final ArgumentCaptor<Puzzle> asked = ArgumentCaptor.forClass(Puzzle.class);
    verify(jobs).submit(asked.capture(), any(), any());
    assertThat(asked.getValue())
        .isEqualTo(new Puzzle(id, "sea", "hard", "Our sea", "", List.of(), Samples.NOW));
    verify(jobs).submit(asked.getValue(), Scenes.find("sea").orElseThrow(), Level.HARD);
  }

  @Test
  void aPuzzleNeedsNoTitle() {
    assertThat(make("farm", "easy", null).getStatusCode().value()).isEqualTo(202);
    final ArgumentCaptor<Puzzle> asked = ArgumentCaptor.forClass(Puzzle.class);
    verify(jobs).submit(asked.capture(), any(), any());
    assertThat(asked.getValue().title()).isEmpty();
    assertThat(asked.getValue().daily()).isFalse();
  }

  @Test
  void anotherMachineAtHomeIsAVisitorToo() throws Exception {
    // No proxy header, but not this machine either (cluster-build#44).
    final MockHttpServletRequest neighbour = new MockHttpServletRequest();
    neighbour.setRemoteAddr("192.0.2.5");
    assertThat(controller.choices(neighbour).get("make")).isEqualTo(false);
    assertThat(
            controller
                .make(new PuzzleController.Ask("sea", "hard", ""), neighbour)
                .getStatusCode()
                .value())
        .isEqualTo(403);
    verify(jobs, never()).submit(any(), any(), any());
    store.save(Samples.puzzle(Samples.ID, "Ours"), FIRST, SECOND);
    assertThat(controller.delete(Samples.ID, neighbour).getStatusCode().value()).isEqualTo(403);
    assertThat(store.find(Samples.ID)).isPresent();
  }

  @Test
  void fromOutsideNobodyMakesAPuzzle() {
    final ResponseEntity<Map<String, String>> res =
        controller.make(new PuzzleController.Ask("sea", "hard", ""), away);
    assertThat(res.getStatusCode().value()).isEqualTo(403);
    assertThat(res.getBody())
        .isEqualTo(Map.of("error", "A new puzzle is painted here every day. Come back tomorrow!"));
    verify(jobs, never()).submit(any(), any(), any());
  }

  @Test
  void saysWhatIsMissing() {
    assertProblem(make("moon", "easy", ""), "Please choose a scene.");
    assertProblem(make(null, "easy", ""), "Please choose a scene.");
    assertProblem(make("farm", "fiendish", ""), "Please choose a level.");
    assertProblem(make("farm", null, ""), "Please choose a level.");
    verify(jobs, never()).submit(any(), any(), any());
  }

  @Test
  void refusesWhenTooManyWait() {
    when(jobs.waiting()).thenReturn(1L);
    assertThat(make("farm", "easy", "").getStatusCode().value()).isEqualTo(202);
    when(jobs.waiting()).thenReturn(2L);
    assertProblem(
        make("farm", "easy", ""),
        "Too many puzzles are waiting to be painted. Please try again in a while.");
  }

  @Test
  void refusesWhenTheWallOfHandMadePuzzlesIsFull() throws Exception {
    // The days' puzzles don't count: they make room for themselves.
    store.save(Samples.daily(Samples.ID, "2026-12-14"), FIRST, SECOND);
    store.save(Samples.daily(Samples.OTHER, "2026-12-13"), FIRST, SECOND);
    store.save(Samples.puzzle(THIRD, "Ours"), FIRST, SECOND);
    assertThat(make("farm", "easy", "").getStatusCode().value()).isEqualTo(202);
    store.save(Samples.puzzle("3f8fad5b-d9cb-469f-a165-70867728950e", "Two"), FIRST, SECOND);
    assertProblem(make("farm", "easy", ""), "The puzzle wall is full. Please delete one first.");
  }

  @Test
  void tellsWhereAPuzzleIs() throws Exception {
    assertThat(controller.puzzle(Samples.ID, home).getStatusCode().value()).isEqualTo(404);

    when(jobs.get(Samples.ID))
        .thenReturn(Optional.of(new PuzzleJobs.Job(PuzzleJobs.Stage.WAITING, 0, 6, null)));
    when(jobs.ahead(Samples.ID)).thenReturn(2L);
    assertThat(controller.puzzle(Samples.ID, home).getBody())
        .containsExactly(
            Map.entry("id", Samples.ID),
            Map.entry("stage", PuzzleJobs.Stage.WAITING),
            Map.entry("found", 0),
            Map.entry("wanted", 6),
            Map.entry("ahead", 2L));

    when(jobs.get(Samples.ID))
        .thenReturn(Optional.of(new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 3, 6, null)));
    assertThat(controller.puzzle(Samples.ID, home).getBody())
        .containsExactly(
            Map.entry("id", Samples.ID),
            Map.entry("stage", PuzzleJobs.Stage.PAINTING),
            Map.entry("found", 3),
            Map.entry("wanted", 6));

    when(jobs.get(Samples.ID))
        .thenReturn(Optional.of(new PuzzleJobs.Job(PuzzleJobs.Stage.FAILED, 1, 6, "Sorry.")));
    assertThat(controller.puzzle(Samples.ID, home).getBody())
        .containsEntry("stage", PuzzleJobs.Stage.FAILED)
        .containsEntry("error", "Sorry.")
        .doesNotContainKey("ahead");

    when(jobs.get(Samples.ID)).thenReturn(Optional.empty());
    store.save(Samples.puzzle(Samples.ID, "Ours"), FIRST, SECOND);
    assertThat(controller.puzzle(Samples.ID, away).getBody())
        .containsExactly(
            Map.entry("id", Samples.ID),
            Map.entry("stage", PuzzleJobs.Stage.DONE),
            Map.entry("scene", "farm"),
            Map.entry("level", "easy"),
            Map.entry("title", "Ours"),
            Map.entry("day", ""),
            Map.entry("spots", List.of(new Spot(0.25, 0.5, 0.1))),
            Map.entry("created", "2026-12-14T12:00:00Z"),
            Map.entry("mine", false));
  }

  @Test
  void listsThePuzzlesNewestFirstNamedAfterTheirSceneWhenUntitled() throws Exception {
    assertThat(controller.puzzles(home)).isEmpty();
    store.save(Samples.puzzle(Samples.ID, "Ours"), FIRST, SECOND);
    store.save(Samples.daily(Samples.OTHER, "2026-12-15"), FIRST, SECOND);
    final List<Map<String, Object>> listed = controller.puzzles(home);
    assertThat(listed).hasSize(2);
    assertThat(listed.get(0))
        .containsEntry("id", Samples.OTHER)
        .containsEntry("title", "At the beach")
        .containsEntry("day", "2026-12-15")
        .containsEntry("level", "hard")
        .containsEntry("mine", true);
    assertThat(listed.get(1)).containsEntry("title", "Ours").containsEntry("day", "");
    assertThat(controller.puzzles(away).get(0)).containsEntry("mine", false);
  }

  @Test
  void aPuzzleOfASceneNoLongerOfferedHasNoName() throws Exception {
    store.save(
        new Puzzle(Samples.ID, "moon", "easy", "", "", List.of(), Samples.NOW), FIRST, SECOND);
    assertThat(controller.puzzles(home).get(0)).containsEntry("title", "");
  }

  @Test
  void tellsWhereTodaysPuzzleIs() throws Exception {
    assertThat(controller.today(home))
        .containsExactly(Map.entry("day", "2026-12-14"), Map.entry("stage", "NONE"));

    when(daily.painting())
        .thenReturn(Optional.of(new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 5, 8, null)));
    assertThat(controller.today(home))
        .containsExactly(
            Map.entry("day", "2026-12-14"),
            Map.entry("stage", PuzzleJobs.Stage.PAINTING),
            Map.entry("found", 5),
            Map.entry("wanted", 8));

    // Once it is kept, a try still listed doesn't matter.
    when(daily.today()).thenReturn(Optional.of(Samples.daily(Samples.ID, "2026-12-14")));
    assertThat(controller.today(away))
        .containsEntry("day", "2026-12-14")
        .containsEntry("stage", PuzzleJobs.Stage.DONE)
        .containsEntry("id", Samples.ID)
        .containsEntry("title", "At the beach")
        .containsEntry("spots", List.of(new Spot(0.5, 0.5, 0.1)))
        .containsEntry("mine", false)
        .doesNotContainKey("found");
  }

  @Test
  void servesBothPicturesForABrowserToKeep() throws Exception {
    store.save(Samples.puzzle(Samples.ID, "Ours"), FIRST, SECOND);
    final ResponseEntity<byte[]> first = controller.first(Samples.ID);
    assertThat(first.getStatusCode().value()).isEqualTo(200);
    assertThat(first.getBody()).isEqualTo(FIRST);
    assertThat(first.getHeaders().getContentType()).hasToString("image/jpeg");
    assertThat(first.getHeaders().getCacheControl()).isEqualTo("max-age=2592000");
    assertThat(controller.second(Samples.ID).getBody()).isEqualTo(SECOND);
    assertThat(controller.first(Samples.OTHER).getStatusCode().value()).isEqualTo(404);
    assertThat(controller.second("nope").getStatusCode().value()).isEqualTo(404);
  }

  @Test
  void onlyTheOwnerDeletesAPuzzle() throws Exception {
    assertThat(controller.delete(Samples.ID, home).getStatusCode().value()).isEqualTo(404);
    store.save(Samples.puzzle(Samples.ID, "Ours"), FIRST, SECOND);
    assertThat(controller.delete(Samples.ID, away).getStatusCode().value()).isEqualTo(403);
    assertThat(store.find(Samples.ID)).isPresent();
    assertThat(controller.delete(Samples.ID, home).getStatusCode().value()).isEqualTo(204);
    assertThat(store.find(Samples.ID)).isEmpty();
  }

  @Test
  void cleansTextOfControlCharactersAndCutsIt() {
    assertThat(PuzzleController.clean(null, 5)).isEmpty();
    assertThat(PuzzleController.clean("  a\tb\u0000 ", 10)).isEqualTo("a b");
    assertThat(PuzzleController.clean("abcdef", 3)).isEqualTo("abc");
    assertThat(PuzzleController.clean("ab cdef", 3)).isEqualTo("ab");
    assertThat(PuzzleController.clean("abc", 3)).isEqualTo("abc");
  }

  @Test
  void byItselfItUsesTheRealClock() {
    final PuzzleController real =
        new PuzzleController(jobs, store, Samples.props("http://x", dir.toString()), daily);
    assertThat(
            real.make(new PuzzleController.Ask("farm", "easy", ""), home).getStatusCode().value())
        .isEqualTo(202);
    final ArgumentCaptor<Puzzle> asked = ArgumentCaptor.forClass(Puzzle.class);
    verify(jobs).submit(asked.capture(), any(), any());
    assertThat(asked.getValue().created()).isAfter(Samples.NOW);
  }
}
