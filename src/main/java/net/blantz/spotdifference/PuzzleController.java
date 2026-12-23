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

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.blantz.appcommons.HomeNetwork;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The page's API: today's puzzle, the puzzles kept, and for the owner making one by hand.
 *
 * <p>There is no sign-in. A request from the machine the app runs on ({@code HomeNetwork.direct})
 * is the owner's: it may make and delete puzzles. Everyone plays everything.
 */
@RestController
@RequestMapping("/api")
public class PuzzleController {

  static final int TITLE_MAX = 60;
  private static final int ID_MAX = 40;

  /** A kept puzzle's pictures never change, so a browser may keep them. */
  private static final Duration KEEP = Duration.ofDays(30);

  private final PuzzleJobs jobs;
  private final PuzzleStore store;
  private final SpotTheDifferenceProperties props;
  private final Daily daily;
  private final Clock clock;

  @Autowired
  public PuzzleController(
      final PuzzleJobs jobs,
      final PuzzleStore store,
      final SpotTheDifferenceProperties props,
      final Daily daily) {
    this(jobs, store, props, daily, Clock.systemUTC());
  }

  PuzzleController(
      final PuzzleJobs jobs,
      final PuzzleStore store,
      final SpotTheDifferenceProperties props,
      final Daily daily,
      final Clock clock) {
    this.jobs = jobs;
    this.store = store;
    this.props = props;
    this.daily = daily;
    this.clock = clock;
  }

  /**
   * What a puzzle is asked for with.
   *
   * @param scene the scene's id
   * @param level the level's id
   * @param title what to call it; may be missing
   */
  public record Ask(@Nullable String scene, @Nullable String level, @Nullable String title) {}

  /**
   * What the page offers: the scenes, the levels, its field's limit, and whether this visitor may
   * make a puzzle.
   */
  @GetMapping("/choices")
  public Map<String, Object> choices(final HttpServletRequest request) {
    final Map<String, Object> view = new LinkedHashMap<>();
    view.put(
        "scenes",
        Scenes.all().stream()
            .map(s -> Map.of("id", s.id(), "label", s.label(), "emoji", s.emoji()))
            .toList());
    view.put(
        "levels",
        Arrays.stream(Level.values())
            .map(
                l ->
                    Map.of(
                        "id", l.id(),
                        "label", l.label(),
                        "differences", l.differences(),
                        "hint", l.hint()))
            .toList());
    view.put("limits", Map.of("title", TITLE_MAX));
    view.put("make", HomeNetwork.direct(request));
    return view;
  }

  /**
   * Starts a puzzle made by hand. Only the owner may: each takes the painter for minutes.
   *
   * @param ask the scene, the level and a title
   * @return 202 with the puzzle's id; 400 with a sentence saying what is wrong; 403 from outside
   */
  @PostMapping("/puzzles")
  public ResponseEntity<Map<String, String>> make(
      @RequestBody final Ask ask, final HttpServletRequest request) {
    if (!HomeNetwork.direct(request)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .body(Map.of("error", "A new puzzle is painted here every day. Come back tomorrow!"));
    }
    final Optional<Scene> scene = Scenes.find(clean(ask.scene(), ID_MAX));
    if (scene.isEmpty()) return problem("Please choose a scene.");
    final Optional<Level> level = Level.of(clean(ask.level(), ID_MAX));
    if (level.isEmpty()) return problem("Please choose a level.");
    if (jobs.waiting() >= props.maxWaiting()) {
      return problem("Too many puzzles are waiting to be painted. Please try again in a while.");
    }
    if (store.all().stream().filter(p -> !p.daily()).count() >= props.maxPuzzles()) {
      return problem("The puzzle wall is full. Please delete one first.");
    }
    final Puzzle puzzle =
        new Puzzle(
            UUID.randomUUID().toString(),
            scene.get().id(),
            level.get().id(),
            clean(ask.title(), TITLE_MAX),
            "",
            List.of(),
            clock.instant());
    jobs.submit(puzzle, scene.get(), level.get());
    return ResponseEntity.accepted().body(Map.of("id", puzzle.id()));
  }

  /**
   * Today's puzzle: done (with the puzzle), waiting or painting (with how many differences it has
   * so far), or none when it couldn't be painted yet.
   */
  @GetMapping("/today")
  public Map<String, Object> today(final HttpServletRequest request) {
    final Map<String, Object> view = new LinkedHashMap<>();
    view.put("day", daily.day());
    final Optional<Puzzle> kept = daily.today();
    final Optional<PuzzleJobs.Job> job = daily.painting();
    if (kept.isPresent()) {
      view.put("stage", PuzzleJobs.Stage.DONE);
      view.putAll(view(kept.get(), request));
    } else if (job.isPresent()) {
      view.put("stage", job.get().stage());
      view.put("found", job.get().found());
      view.put("wanted", job.get().wanted());
    } else {
      view.put("stage", "NONE");
    }
    return view;
  }

  /**
   * Where a puzzle is: waiting (with how many are ahead), painting (with how many differences it
   * has so far), done (with the puzzle), failed.
   */
  @GetMapping("/puzzles/{id}")
  public ResponseEntity<Map<String, Object>> puzzle(
      @PathVariable final String id, final HttpServletRequest request) {
    final Optional<PuzzleJobs.Job> job = jobs.get(id);
    final Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", id);
    if (job.isPresent()) {
      view.put("stage", job.get().stage());
      view.put("found", job.get().found());
      view.put("wanted", job.get().wanted());
      if (job.get().error() != null) view.put("error", job.get().error());
      if (job.get().stage() == PuzzleJobs.Stage.WAITING) view.put("ahead", jobs.ahead(id));
      return ResponseEntity.ok(view);
    }
    final Optional<Puzzle> kept = store.find(id);
    if (kept.isEmpty()) return ResponseEntity.notFound().build();
    view.put("stage", PuzzleJobs.Stage.DONE);
    view.putAll(view(kept.get(), request));
    return ResponseEntity.ok(view);
  }

  /** The puzzles made so far, newest first. */
  @GetMapping("/puzzles")
  public List<Map<String, Object>> puzzles(final HttpServletRequest request) {
    return store.all().stream().map(p -> view(p, request)).toList();
  }

  /** A finished puzzle's first picture: the scene as it was painted. */
  @GetMapping("/puzzles/{id}/first")
  public ResponseEntity<byte[]> first(@PathVariable final String id) {
    return picture(store.first(id));
  }

  /** A finished puzzle's second picture: the scene with the differences. */
  @GetMapping("/puzzles/{id}/second")
  public ResponseEntity<byte[]> second(@PathVariable final String id) {
    return picture(store.second(id));
  }

  /** Removes a puzzle. The owner may; anyone else gets 403. */
  @DeleteMapping("/puzzles/{id}")
  public ResponseEntity<Void> delete(
      @PathVariable final String id, final HttpServletRequest request) throws IOException {
    if (store.find(id).isEmpty()) return ResponseEntity.notFound().build();
    if (!HomeNetwork.direct(request)) return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    store.delete(id);
    return ResponseEntity.noContent().build();
  }

  /**
   * A puzzle as the page shows it: what it is called, the day it is the puzzle of, where its
   * differences are, and whether the visitor may delete it.
   */
  private static Map<String, Object> view(final Puzzle puzzle, final HttpServletRequest request) {
    final Map<String, Object> view = new LinkedHashMap<>();
    view.put("id", puzzle.id());
    view.put("scene", puzzle.scene());
    view.put("level", puzzle.level());
    // What an untitled puzzle is called: its scene.
    view.put(
        "title",
        puzzle.title().isEmpty()
            ? Scenes.find(puzzle.scene()).map(Scene::label).orElse("")
            : puzzle.title());
    view.put("day", puzzle.day());
    view.put("spots", puzzle.spots());
    view.put("created", puzzle.created().toString());
    view.put("mine", HomeNetwork.direct(request));
    return view;
  }

  private static ResponseEntity<byte[]> picture(final Optional<byte[]> jpeg) {
    return jpeg.map(
            bytes ->
                ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .cacheControl(CacheControl.maxAge(KEEP))
                    .body(bytes))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  private static ResponseEntity<Map<String, String>> problem(final String sentence) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", sentence));
  }

  /** Text without control characters, trimmed, cut to {@code max}. */
  static String clean(final @Nullable String value, final int max) {
    if (value == null) return "";
    final String text = value.replaceAll("\\p{Cntrl}", " ").strip();
    return text.substring(0, Math.min(text.length(), max)).strip();
  }
}
