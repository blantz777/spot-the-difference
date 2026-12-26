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

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Makes puzzles one at a time, in the order asked for: the scene from the router, then the scene
 * with one thing changed, again and again, until enough differences are found, then into the store.
 */
@Service
public class PuzzleJobs {

  /** Where a puzzle is on its way. */
  public enum Stage {
    WAITING,
    PAINTING,
    DONE,
    FAILED
  }

  /**
   * A puzzle being made.
   *
   * @param stage where it is
   * @param found how many differences it has so far
   * @param wanted how many it should have
   * @param error a sentence for the maker when it failed
   */
  public record Job(Stage stage, int found, int wanted, @Nullable String error) {}

  static final String FAILED =
      "The puzzle couldn't be painted this time. Please try again in a few minutes.";

  static final String TOO_FEW =
      "The painter didn't change enough this time. Please try again, or try another scene.";

  /** A puzzle with fewer differences than this is no puzzle. */
  static final int FEWEST = 3;

  /** How many differences one changed picture may give: more would all be the same sort. */
  static final int PER_CHANGE = 2;

  private static final Logger log = LoggerFactory.getLogger(PuzzleJobs.class);

  private final ArtClient art;
  private final PuzzleStore store;
  private final ExecutorService worker;
  private final Map<String, Job> jobs = new ConcurrentHashMap<>();

  @Autowired
  public PuzzleJobs(final ArtClient art, final PuzzleStore store) {
    this(art, store, Executors.newSingleThreadExecutor(r -> new Thread(r, "puzzle-painter")));
  }

  PuzzleJobs(final ArtClient art, final PuzzleStore store, final ExecutorService worker) {
    this.art = art;
    this.store = store;
    this.worker = worker;
  }

  /** Puts a puzzle in line to be painted. */
  public void submit(final Puzzle puzzle, final Scene scene, final Level level) {
    jobs.put(puzzle.id(), new Job(Stage.WAITING, 0, level.differences(), null));
    worker.execute(() -> make(puzzle, scene, level));
  }

  /** A puzzle's job, while the app remembers it: waiting, painting, or failed. */
  public Optional<Job> get(final String id) {
    return Optional.ofNullable(jobs.get(id));
  }

  /** Forgets a puzzle that failed, once whoever asked for it has seen so. */
  public void forget(final String id) {
    jobs.computeIfPresent(id, (key, job) -> job.stage() == Stage.FAILED ? null : job);
  }

  /** How many puzzles wait or are being painted. */
  public long waiting() {
    return jobs.values().stream().filter(j -> j.stage() != Stage.FAILED).count();
  }

  /** How many puzzles are in line ahead of one that waits. */
  public long ahead(final String id) {
    return get(id).filter(j -> j.stage() == Stage.WAITING).isPresent() ? waiting() - 1 : 0;
  }

  private void make(final Puzzle puzzle, final Scene scene, final Level level) {
    final int wanted = level.differences();
    jobs.put(puzzle.id(), new Job(Stage.PAINTING, 0, wanted, null));
    final long start = System.nanoTime();
    // The painter's seeds are the puzzle's own, so a puzzle can be painted again as it was.
    final int seed = puzzle.id().hashCode() & 0x3fff_ffff;
    try {
      final byte[] painted = art.scene(Scenes.prompt(scene), seed);
      final Assembly assembly = new Assembly(Pictures.read(painted), level.smallest());
      int found = 0;
      int asked = 0;
      for (final String change : Scenes.shuffled(scene, seed)) {
        if (found >= wanted) break;
        asked++;
        final byte[] changed = art.changed(Scenes.change(change), painted, seed + asked);
        found +=
            assembly.add(
                Pictures.read(changed),
                Math.min(PER_CHANGE, wanted - found),
                Scenes.removes(change));
        jobs.put(puzzle.id(), new Job(Stage.PAINTING, found, wanted, null));
      }
      if (found < FEWEST) {
        log.warn("Puzzle {} ({}): only {} differences", puzzle.id(), scene.id(), found);
        jobs.put(puzzle.id(), new Job(Stage.FAILED, found, wanted, TOO_FEW));
        return;
      }
      store.save(
          puzzle.with(assembly.spots()),
          Pictures.jpeg(assembly.first()),
          Pictures.jpeg(assembly.second()));
      jobs.remove(puzzle.id());
      log.info(
          "Puzzle {} ({}, {}): {} differences from {} changes in {} s",
          puzzle.id(),
          scene.id(),
          level.id(),
          found,
          asked,
          (System.nanoTime() - start) / 1_000_000_000L);
    } catch (IOException | RuntimeException e) {
      // Whatever went wrong, the maker is told and the line moves on.
      fail(puzzle, wanted, e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      fail(puzzle, wanted, e);
    }
  }

  private void fail(final Puzzle puzzle, final int wanted, final Exception e) {
    log.warn("Puzzle {} failed -- {}", puzzle.id(), e.toString());
    jobs.put(puzzle.id(), new Job(Stage.FAILED, 0, wanted, FAILED));
  }

  @PreDestroy
  void stop() {
    worker.shutdownNow();
  }
}
