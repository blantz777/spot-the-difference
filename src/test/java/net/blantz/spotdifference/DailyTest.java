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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

class DailyTest {

  private static final byte[] JPEG = {1};
  private static final PuzzleJobs.Job PAINTING =
      new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 2, 8, null);
  private static final PuzzleJobs.Job WAITING =
      new PuzzleJobs.Job(PuzzleJobs.Stage.WAITING, 0, 8, null);
  private static final PuzzleJobs.Job FAILED =
      new PuzzleJobs.Job(PuzzleJobs.Stage.FAILED, 0, 8, PuzzleJobs.FAILED);

  @TempDir Path dir;

  private final PuzzleJobs jobs = mock(PuzzleJobs.class);
  private final AtomicReference<Instant> now = new AtomicReference<>(Samples.NOW);
  private final AtomicInteger made = new AtomicInteger();
  private PuzzleStore store;
  private Daily daily;

  /** A clock that says what the test says. */
  private final class TestClock extends Clock {
    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(final ZoneId zone) {
      return this;
    }

    @Override
    public Instant instant() {
      return now.get();
    }
  }

  @BeforeEach
  void setUp() {
    store = new PuzzleStore(dir);
    daily = new Daily(jobs, store, 2, new TestClock(), () -> "id-" + made.incrementAndGet());
    when(jobs.get(any())).thenReturn(Optional.empty());
  }

  @Test
  void startsTheDaysPuzzleWhenThereIsNone() {
    assertThat(daily.day()).isEqualTo("2026-12-14");
    assertThat(daily.today()).isEmpty();
    assertThat(daily.painting()).isEmpty();

    daily.check();
    // The date picks the scene and the level: day 20801 is the second scene and the third level.
    verify(jobs)
        .submit(
            new Puzzle("id-1", "beach", "hard", "", "2026-12-14", List.of(), Samples.NOW),
            Scenes.find("beach").orElseThrow(),
            Level.HARD);
    verify(jobs).forget("");
  }

  @Test
  void aPuzzleOfAnotherDayIsNotTodays() throws IOException {
    store.save(Samples.daily(Samples.OTHER, "2026-12-13"), JPEG, JPEG);
    assertThat(daily.today()).isEmpty();
    final Puzzle todays = Samples.daily(Samples.ID, "2026-12-14");
    store.save(todays, JPEG, JPEG);
    assertThat(daily.today()).contains(todays);
  }

  @Test
  void theAppsOwnDailyGivesEachPuzzleAnIdOfItsOwn() {
    final Daily real = new Daily(jobs, store, Samples.props("http://x", dir.toString()));
    real.check();
    final ArgumentCaptor<Puzzle> asked = ArgumentCaptor.forClass(Puzzle.class);
    verify(jobs).submit(asked.capture(), any(), any());
    assertThat(asked.getValue().id()).matches("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    assertThat(store.find(asked.getValue().id())).isEmpty();
  }

  @Test
  void waitsWhileTheDaysPuzzleIsOnItsWay() {
    daily.check();
    when(jobs.get("id-1")).thenReturn(Optional.of(WAITING));
    assertThat(daily.painting()).contains(WAITING);
    daily.check();
    when(jobs.get("id-1")).thenReturn(Optional.of(PAINTING));
    assertThat(daily.painting()).contains(PAINTING);
    daily.check();
    verify(jobs, times(1)).submit(any(), any(), any());
  }

  @Test
  void triesAnotherSceneAfterAFailureAFewTimesADay() {
    daily.check();
    when(jobs.get(any())).thenReturn(Optional.of(FAILED));
    assertThat(daily.painting()).isEmpty();
    for (int i = 0; i < 6; i++) daily.check();
    verify(jobs).forget("id-1");
    verify(jobs)
        .submit(puzzle("id-2", "playground"), Scenes.find("playground").orElseThrow(), Level.HARD);
    verify(jobs).submit(puzzle("id-3", "space"), Scenes.find("space").orElseThrow(), Level.HARD);
    verify(jobs).submit(puzzle("id-4", "sea"), Scenes.find("sea").orElseThrow(), Level.HARD);
    verify(jobs, times(Daily.TRIES)).submit(any(), any(), any());
    assertThat(made.get()).isEqualTo(4);
  }

  private static Puzzle puzzle(final String id, final String scene) {
    return new Puzzle(id, scene, "hard", "", "2026-12-14", List.of(), Samples.NOW);
  }

  @Test
  void aNewDayStartsAfresh() {
    daily.check();
    when(jobs.get(any())).thenReturn(Optional.of(FAILED));
    for (int i = 0; i < 6; i++) daily.check();
    when(jobs.get("id-4")).thenReturn(Optional.of(PAINTING));
    assertThat(daily.painting()).contains(PAINTING);

    now.set(Samples.NOW.plus(Duration.ofDays(1)));
    assertThat(daily.day()).isEqualTo("2026-12-15");
    // Yesterday's try is not today's puzzle on its way.
    assertThat(daily.painting()).isEmpty();
    when(jobs.get(any())).thenReturn(Optional.empty());
    daily.check();
    verify(jobs)
        .submit(
            new Puzzle("id-5", "playground", "easy", "", "2026-12-15", List.of(), now.get()),
            Scenes.find("playground").orElseThrow(),
            Level.EASY);
    // The day before the scenes begin again from the first.
    now.set(Instant.parse("2026-12-21T03:00:00Z"));
    daily.check();
    verify(jobs)
        .submit(
            new Puzzle("id-6", "farm", "easy", "", "2026-12-21", List.of(), now.get()),
            Scenes.find("farm").orElseThrow(),
            Level.EASY);
  }

  @Test
  void leavesAKeptPuzzleAloneAndDropsDaysLongPast() throws IOException {
    final Puzzle today = Samples.daily(Samples.ID, "2026-12-14");
    store.save(today, JPEG, JPEG);
    store.save(Samples.daily(Samples.OTHER, "2026-12-13"), JPEG, JPEG);
    store.save(Samples.daily("2f8fad5b-d9cb-469f-a165-70867728950e", "2026-12-12"), JPEG, JPEG);
    store.save(Samples.daily("3f8fad5b-d9cb-469f-a165-70867728950e", "2026-12-11"), JPEG, JPEG);
    // One made by hand, older than all of them, is nobody's day and stays.
    store.save(
        new Puzzle(
            "4f8fad5b-d9cb-469f-a165-70867728950e",
            "farm",
            "easy",
            "Ours",
            "",
            List.of(),
            Instant.parse("2026-12-01T00:00:00Z")),
        JPEG,
        JPEG);

    assertThat(daily.today()).contains(today);
    daily.check();
    verify(jobs, never()).submit(any(), any(), any());
    assertThat(store.all().stream().map(Puzzle::day))
        .containsExactly("2026-12-14", "2026-12-13", "");
  }

  @Test
  void keepsEveryDayWhenThereAreFewerThanItKeeps() throws IOException {
    store.save(Samples.daily(Samples.ID, "2026-12-14"), JPEG, JPEG);
    store.save(Samples.daily(Samples.OTHER, "2026-12-13"), JPEG, JPEG);
    daily.check();
    assertThat(store.all()).hasSize(2);
    final Daily one = new Daily(jobs, store, 1, new TestClock(), () -> "x");
    one.check();
    assertThat(store.all().stream().map(Puzzle::day)).containsExactly("2026-12-14");
  }

  @Test
  void aDayThatCantBeDeletedIsLeftForNextTime() throws IOException {
    final PuzzleStore stuck = mock(PuzzleStore.class);
    when(stuck.all())
        .thenReturn(
            List.of(
                Samples.daily(Samples.ID, "2026-12-14"),
                Samples.daily(Samples.OTHER, "2026-12-13"),
                Samples.daily("third", "2026-12-12")));
    doThrow(new IOException("busy")).when(stuck).delete(Samples.OTHER);
    new Daily(jobs, stuck, 1, new TestClock(), () -> "x").check();
    verify(stuck).delete(Samples.OTHER);
    verify(stuck).delete("third");
  }

  @Test
  void byItselfItGoesByThisMachinesDate() {
    final Daily real = new Daily(jobs, store, Samples.props("http://x", dir.toString()));
    assertThat(real.day()).isEqualTo(LocalDate.now(ZoneId.systemDefault()).toString());
    real.check();
    verify(jobs).submit(any(), any(), any());
  }
}
