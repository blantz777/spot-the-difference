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

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * The puzzle of the day: painted by the app itself, so nobody waits for it.
 *
 * <p>Every few minutes it looks whether today's puzzle is kept. If not, and none is on its way, one
 * is put in line: the first look after midnight starts the day's puzzle, and a look after a restart
 * starts it again. The scene and the level go round by the date. A try that fails is followed by
 * another scene, a few times a day at most.
 */
@Service
public class Daily {

  /** How often a day's puzzle is tried: each try takes the painter for minutes. */
  static final int TRIES = 4;

  private static final Logger log = LoggerFactory.getLogger(Daily.class);

  private final PuzzleJobs jobs;
  private final PuzzleStore store;
  private final int kept;
  private final Clock clock;
  private final Supplier<String> ids;

  private final Object lock = new Object();
  private String day = "";
  private String pending = "";
  private int tries;

  @Autowired
  public Daily(
      final PuzzleJobs jobs, final PuzzleStore store, final SpotTheDifferenceProperties props) {
    this(
        jobs,
        store,
        props.dailyKept(),
        Clock.system(ZoneId.systemDefault()),
        () -> UUID.randomUUID().toString());
  }

  Daily(
      final PuzzleJobs jobs,
      final PuzzleStore store,
      final int kept,
      final Clock clock,
      final Supplier<String> ids) {
    this.jobs = jobs;
    this.store = store;
    this.kept = kept;
    this.clock = clock;
    this.ids = ids;
  }

  /** Today's date, as a kept puzzle names its day. */
  public String day() {
    return LocalDate.now(clock).toString();
  }

  /** Today's puzzle, once it is painted. */
  public Optional<Puzzle> today() {
    final String today = day();
    return store.all().stream().filter(p -> p.day().equals(today)).findFirst();
  }

  /** Today's puzzle on its way, while it waits or is painted. */
  public Optional<PuzzleJobs.Job> painting() {
    synchronized (lock) {
      return day.equals(day())
          ? jobs.get(pending).filter(job -> job.stage() != PuzzleJobs.Stage.FAILED)
          : Optional.empty();
    }
  }

  /** Has today's puzzle painted unless it is there or on its way, and drops days long past. */
  @Scheduled(
      initialDelayString = "${spot-the-difference.daily-first-check-ms:20000}",
      fixedDelayString = "${spot-the-difference.daily-check-ms:300000}")
  public void check() {
    synchronized (lock) {
      final LocalDate today = LocalDate.now(clock);
      if (!day.equals(today.toString())) {
        day = today.toString();
        pending = "";
        tries = 0;
      }
      if (today().isPresent()) {
        prune();
        return;
      }
      if (painting().isPresent()) return;
      jobs.forget(pending);
      if (tries >= TRIES) return;
      final List<Scene> scenes = Scenes.all();
      final Scene scene = scenes.get(Math.floorMod(today.toEpochDay() + tries, scenes.size()));
      final List<Level> levels = List.of(Level.values());
      final Level level = levels.get(Math.floorMod(today.toEpochDay(), levels.size()));
      pending = ids.get();
      tries++;
      log.info("Daily: {} is {} ({}), try {}", day, scene.id(), level.id(), tries);
      jobs.submit(
          new Puzzle(pending, scene.id(), level.id(), "", day, List.of(), clock.instant()),
          scene,
          level);
    }
  }

  /** Deletes the days' puzzles past the newest {@code kept}. */
  private void prune() {
    final List<Puzzle> days = store.all().stream().filter(Puzzle::daily).toList();
    for (final Puzzle old : days.subList(Math.min(kept, days.size()), days.size())) {
      try {
        store.delete(old.id());
      } catch (IOException e) {
        log.warn("Daily: can't delete {} of {} -- {}", old.id(), old.day(), e.toString());
      }
    }
  }
}
