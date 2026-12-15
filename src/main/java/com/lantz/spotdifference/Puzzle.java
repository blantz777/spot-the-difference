package com.lantz.spotdifference;

import java.time.Instant;
import java.util.List;

/**
 * A puzzle as kept.
 *
 * @param id its id
 * @param scene the scene it shows ({@link Scene#id()})
 * @param level how hard it was asked to be ({@link Level#id()})
 * @param title what its maker called it; empty for the scene's own name
 * @param day the day it is the puzzle of ("2026-12-15"); empty for one made by hand
 * @param spots where its differences are
 * @param created when it was asked for
 */
public record Puzzle(
    String id,
    String scene,
    String level,
    String title,
    String day,
    List<Spot> spots,
    Instant created) {

  /** The same puzzle with its differences found. */
  public Puzzle with(final List<Spot> found) {
    return new Puzzle(id, scene, level, title, day, List.copyOf(found), created);
  }

  /** Whether it is a day's puzzle, painted by the app itself. */
  public boolean daily() {
    return !day.isEmpty();
  }
}
