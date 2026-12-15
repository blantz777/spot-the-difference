package com.lantz.spotdifference;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/** How hard a puzzle is: how many differences there are, and how small one may be. */
public enum Level {
  EASY("Easy", 4, 0.0018, "Four differences, all easy to see."),
  MEDIUM("Medium", 6, 0.0010, "Six differences, some of them small."),
  HARD("Hard", 8, 0.0005, "Eight differences, down to the smallest details.");

  private final String label;
  private final int differences;
  private final double smallest;
  private final String hint;

  Level(final String label, final int differences, final double smallest, final String hint) {
    this.label = label;
    this.differences = differences;
    this.smallest = smallest;
    this.hint = hint;
  }

  /** The level with this id ("easy"), if there is one. */
  public static Optional<Level> of(final String id) {
    return Arrays.stream(values()).filter(level -> level.id().equals(id)).findFirst();
  }

  /** Its id, as the page and a kept puzzle name it. */
  public String id() {
    return name().toLowerCase(Locale.ROOT);
  }

  /** What the page calls it. */
  public String label() {
    return label;
  }

  /** How many differences a puzzle of this level should have. */
  public int differences() {
    return differences;
  }

  /** The smallest difference kept, as a share of the picture's pixels. */
  public double smallest() {
    return smallest;
  }

  /** A sentence about it for the page. */
  public String hint() {
    return hint;
  }
}
