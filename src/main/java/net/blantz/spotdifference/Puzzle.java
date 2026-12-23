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
