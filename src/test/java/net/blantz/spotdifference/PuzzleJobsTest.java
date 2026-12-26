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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import net.blantz.appcommons.testing.DirectExecutorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

class PuzzleJobsTest {

  private static final int SEED = Samples.ID.hashCode() & 0x3fff_ffff;
  private static final BufferedImage SCENE = Samples.plain(320, 240);
  private static final byte[] PAINTED = Samples.png(SCENE);
  private static final Scene FARM = Scenes.find("farm").orElseThrow();
  private static final Puzzle ASKED =
      new Puzzle(Samples.ID, "farm", "easy", "Ours", "", List.of(), Samples.NOW);

  @TempDir Path dir;

  private final ArtClient art = mock(ArtClient.class);

  /** Keeps what is submitted until told to run it. */
  private static final class Held extends DirectExecutorService {
    private final List<Runnable> tasks = new ArrayList<>();

    @Override
    public void execute(final Runnable command) {
      tasks.add(command);
    }

    void runNext() {
      tasks.remove(0).run();
    }
  }

  /** The scene with something changed at each of these places of a three by three grid. */
  private static byte[] changedAt(final int... places) {
    BufferedImage picture = SCENE;
    for (final int place : places) {
      picture = Samples.with(picture, 20 + 100 * (place % 3), 20 + 80 * (place / 3), 30, 20);
    }
    return Samples.png(picture);
  }

  private PuzzleJobs jobs(final PuzzleStore store) {
    return new PuzzleJobs(art, store, new DirectExecutorService());
  }

  @Test
  void paintsAChangeAtATimeUntilEnoughDifferencesAreFound() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    final Held held = new Held();
    final PuzzleJobs jobs = new PuzzleJobs(art, store, held);
    final List<PuzzleJobs.Job> seen = new ArrayList<>();
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenAnswer(
            call -> {
              seen.add(jobs.get(Samples.ID).orElseThrow());
              return changedAt(seen.size() - 1);
            });

    jobs.submit(ASKED, FARM, Level.EASY);
    assertThat(jobs.get(Samples.ID))
        .contains(new PuzzleJobs.Job(PuzzleJobs.Stage.WAITING, 0, 4, null));
    assertThat(jobs.waiting()).isEqualTo(1);
    assertThat(store.find(Samples.ID)).isEmpty();

    held.runNext();
    verify(art).scene(Scenes.prompt(FARM), SEED);
    final List<String> changes = Scenes.shuffled(FARM, SEED);
    for (int n = 0; n < 4; n++) {
      verify(art).changed(Scenes.change(changes.get(n)), PAINTED, SEED + n + 1);
    }
    verify(art, times(4)).changed(any(), any(), anyInt());
    assertThat(seen)
        .containsExactly(
            new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 0, 4, null),
            new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 1, 4, null),
            new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 2, 4, null),
            new PuzzleJobs.Job(PuzzleJobs.Stage.PAINTING, 3, 4, null));
    assertThat(jobs.get(Samples.ID)).isEmpty();
    assertThat(jobs.waiting()).isZero();

    final Puzzle kept = store.find(Samples.ID).orElseThrow();
    assertThat(kept.spots()).hasSize(4);
    assertThat(kept.spots().get(0)).isEqualTo(new Spot(0.1094, 0.125, 0.1063));
    assertThat(kept).isEqualTo(ASKED.with(kept.spots()));
    final BufferedImage first = Pictures.read(store.first(Samples.ID).orElseThrow());
    final BufferedImage second = Pictures.read(store.second(Samples.ID).orElseThrow());
    assertThat(first.getWidth()).isEqualTo(320);
    assertThat(first.getRGB(35, 30) & 0xff).isLessThan(0x20);
    assertThat(second.getRGB(35, 30) & 0xff).isGreaterThan(0xd0);
    assertThat(second.getRGB(135, 30) & 0xff).isGreaterThan(0xd0);
    assertThat(second.getRGB(35, 110) & 0xff).isGreaterThan(0xd0);
    assertThat(second.getRGB(135, 110) & 0xff).isLessThan(0x20);
    assertThat(second.getRGB(235, 190) & 0xff).isLessThan(0x20);
  }

  @Test
  @ExtendWith(OutputCaptureExtension.class)
  void theLogSaysHowLongAPuzzleTook(final CapturedOutput output) throws Exception {
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt())).thenReturn(changedAt(0, 1), changedAt(3, 4));
    jobs(new PuzzleStore(dir)).submit(ASKED, FARM, Level.EASY);
    // Seconds since the puzzle was started, not a clock's reading.
    assertThat(output.getOut())
        .containsPattern("\\(farm, easy\\): 4 differences from 2 changes in \\d{1,2} s\\b");
  }

  @Test
  void oneChangedPictureGivesTwoDifferencesAtMost() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenReturn(changedAt(0, 1, 2), changedAt(2, 3, 4), changedAt(8));
    jobs(store).submit(ASKED, FARM, Level.EASY);
    verify(art, times(2)).changed(any(), any(), anyInt());
    assertThat(store.find(Samples.ID).orElseThrow().spots()).hasSize(4);
  }

  @Test
  void whatIsTakenAwayCountsOnlyWhenNothingElseWentWithIt() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    final List<String> removals = new ArrayList<>();
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenAnswer(
            call -> {
              final String prompt = call.getArgument(0);
              if (!Scenes.removes(prompt)) return PAINTED;
              removals.add(prompt);
              // The first took a neighbour too; the others took just what was asked.
              return removals.size() == 1 ? changedAt(0, 1) : changedAt(removals.size());
            });
    jobs(store).submit(ASKED, FARM, Level.EASY);
    verify(art, times(16)).changed(any(), any(), anyInt());
    assertThat(removals).hasSize(4);
    assertThat(store.find(Samples.ID).orElseThrow().spots()).hasSize(3);
    final BufferedImage second = Pictures.read(store.second(Samples.ID).orElseThrow());
    assertThat(second.getRGB(35, 30) & 0xff).isLessThan(0x20);
    assertThat(second.getRGB(135, 30) & 0xff).isLessThan(0x20);
    assertThat(second.getRGB(235, 30) & 0xff).isGreaterThan(0xd0);
  }

  @Test
  void theLastChangeGivesOnlyWhatIsStillWanted() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenReturn(changedAt(0), changedAt(1), changedAt(2), changedAt(3, 4));
    jobs(store).submit(ASKED, FARM, Level.EASY);
    verify(art, times(4)).changed(any(), any(), anyInt());
    assertThat(store.find(Samples.ID).orElseThrow().spots()).hasSize(4);
  }

  @Test
  void threeDifferencesAreStillAPuzzle() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenReturn(changedAt(0), changedAt(1), changedAt(2), PAINTED);
    final PuzzleJobs jobs = jobs(store);
    jobs.submit(ASKED, FARM, Level.EASY);
    // Every change the scene has was asked for.
    verify(art, times(16)).changed(any(), any(), anyInt());
    assertThat(store.find(Samples.ID).orElseThrow().spots()).hasSize(3);
    assertThat(jobs.get(Samples.ID)).isEmpty();
  }

  @Test
  void twoDifferencesAreTooFew() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt())).thenReturn(changedAt(0), changedAt(1), PAINTED);
    final PuzzleJobs jobs = jobs(store);
    jobs.submit(ASKED, FARM, Level.EASY);
    assertThat(jobs.get(Samples.ID))
        .contains(new PuzzleJobs.Job(PuzzleJobs.Stage.FAILED, 2, 4, PuzzleJobs.TOO_FEW));
    assertThat(store.all()).isEmpty();
    assertThat(jobs.waiting()).isZero();
  }

  @Test
  void countsWhoIsAheadAndForgetsOnlyWhatFailed() throws Exception {
    final Held held = new Held();
    final PuzzleJobs jobs = new PuzzleJobs(art, new PuzzleStore(dir), held);
    when(art.scene(any(), anyInt())).thenThrow(new IOException("down"));
    jobs.submit(ASKED, FARM, Level.EASY);
    jobs.submit(Samples.puzzle(Samples.OTHER, "Two"), FARM, Level.HARD);
    jobs.submit(Samples.puzzle("third", "Three"), FARM, Level.MEDIUM);
    assertThat(jobs.waiting()).isEqualTo(3);
    assertThat(jobs.ahead(Samples.OTHER)).isEqualTo(2);
    assertThat(jobs.ahead("nobody")).isZero();
    assertThat(jobs.get(Samples.OTHER))
        .contains(new PuzzleJobs.Job(PuzzleJobs.Stage.WAITING, 0, 8, null));

    held.runNext();
    assertThat(jobs.get(Samples.ID))
        .contains(new PuzzleJobs.Job(PuzzleJobs.Stage.FAILED, 0, 4, PuzzleJobs.FAILED));
    assertThat(jobs.waiting()).isEqualTo(2);
    assertThat(jobs.ahead(Samples.OTHER)).isEqualTo(1);
    // One that failed is ahead of nobody, and is the only kind forgotten.
    assertThat(jobs.ahead(Samples.ID)).isZero();
    jobs.forget(Samples.OTHER);
    jobs.forget("nobody");
    assertThat(jobs.get(Samples.OTHER)).isPresent();
    jobs.forget(Samples.ID);
    assertThat(jobs.get(Samples.ID)).isEmpty();
  }

  @Test
  void aChangeThatCantBePaintedFailsThePuzzle() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    when(art.scene(any(), anyInt())).thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenReturn(changedAt(0))
        .thenThrow(new IOException("art error: HTTP 503 from the router"));
    final PuzzleJobs jobs = jobs(store);
    jobs.submit(ASKED, FARM, Level.EASY);
    assertThat(jobs.get(Samples.ID))
        .contains(new PuzzleJobs.Job(PuzzleJobs.Stage.FAILED, 0, 4, PuzzleJobs.FAILED));
    assertThat(store.all()).isEmpty();
  }

  @Test
  void whatIsNoPictureFailsThePuzzle() throws Exception {
    when(art.scene(any(), anyInt())).thenReturn(new byte[] {1, 2, 3});
    final PuzzleJobs jobs = jobs(new PuzzleStore(dir));
    jobs.submit(ASKED, FARM, Level.EASY);
    assertThat(jobs.get(Samples.ID).orElseThrow().stage()).isEqualTo(PuzzleJobs.Stage.FAILED);
    verify(art, never()).changed(any(), any(), anyInt());
  }

  @Test
  void anUnexpectedErrorFailsThePuzzleAndTheLineMovesOn() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    when(art.scene(any(), anyInt()))
        .thenThrow(new IllegalStateException("boom"))
        .thenReturn(PAINTED);
    when(art.changed(any(), any(), anyInt()))
        .thenReturn(changedAt(0), changedAt(1), changedAt(2), changedAt(3));
    final PuzzleJobs jobs = jobs(store);
    jobs.submit(ASKED, FARM, Level.EASY);
    assertThat(jobs.get(Samples.ID).orElseThrow().error()).isEqualTo(PuzzleJobs.FAILED);
    jobs.submit(Samples.puzzle(Samples.OTHER, "Two"), FARM, Level.EASY);
    assertThat(store.find(Samples.OTHER)).isPresent();
  }

  @Test
  void anInterruptionFailsThePuzzleAndStaysAnInterruption() throws Exception {
    when(art.scene(any(), anyInt())).thenThrow(new InterruptedException("stop"));
    final PuzzleJobs jobs = jobs(new PuzzleStore(dir));
    jobs.submit(ASKED, FARM, Level.EASY);
    assertThat(Thread.interrupted()).isTrue();
    assertThat(jobs.get(Samples.ID))
        .contains(new PuzzleJobs.Job(PuzzleJobs.Stage.FAILED, 0, 4, PuzzleJobs.FAILED));
  }

  @Test
  void stoppingStopsThePainter() {
    final ExecutorService worker = new DirectExecutorService();
    new PuzzleJobs(art, new PuzzleStore(dir), worker).stop();
    assertThat(worker.isShutdown()).isTrue();
    // The painter it makes for itself is stopped the same way.
    new PuzzleJobs(art, new PuzzleStore(dir)).stop();
  }

  @Test
  void paintsOnAThreadOfItsOwn() throws Exception {
    final PuzzleStore store = new PuzzleStore(dir);
    final List<String> threads = new ArrayList<>();
    when(art.scene(any(), anyInt()))
        .thenAnswer(
            call -> {
              threads.add(Thread.currentThread().getName());
              throw new IOException("down");
            });
    final PuzzleJobs jobs = new PuzzleJobs(art, store);
    jobs.submit(ASKED, FARM, Level.EASY);
    for (int i = 0; i < 200 && jobs.waiting() > 0; i++) Thread.sleep(10);
    jobs.stop();
    assertThat(threads).containsExactly("puzzle-painter");
  }
}
