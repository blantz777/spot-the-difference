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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Finds where a repainted picture differs from the picture it was painted from.
 *
 * <p>The painter is asked for one change, but it paints the whole picture again: nearly the same
 * everywhere, and really different in one place or a few (asked to take the sun away, it may take
 * the clouds too). Both pictures are smoothed, compared pixel by pixel, and every pixel that
 * differs clearly is kept; specks are dropped, and what lies close together is one patch. Each
 * patch is a difference of its own.
 */
final class Differences {

  /** How far apart a colour channel must be, after smoothing, for a pixel to count as changed. */
  static final int CLEARLY = 45;

  /** Smoothing before comparing: a square of this many pixels to each side. */
  static final int SMOOTH = 3;

  /** Changed pixels in a group thinner than this (to each side) are specks and stray lines. */
  static final int SPECK = 2;

  /** Changed pixels this close (to each side, twice over) belong to one patch. */
  static final int NEAR = 16;

  /** A patch reaches this far past its changed pixels, so its outline comes along. */
  static final int GROW = 12;

  /** When more of the picture than this changed, the painter painted another picture. */
  static final double TOO_MUCH = 0.12;

  /** A patch wider than this share of the picture is no detail any more. */
  static final double WIDEST = 0.45;

  /** A patch taller than this share of the picture is no detail any more. */
  static final double TALLEST = 0.55;

  private static final Logger log = LoggerFactory.getLogger(Differences.class);
  private static final int[] CHANNELS = {16, 8, 0};

  private Differences() {}

  /**
   * One place where the two pictures differ.
   *
   * @param mask 1 for each pixel of the picture that belongs to the patch
   * @param left the left edge of its changed pixels
   * @param top their top edge
   * @param width how wide they reach
   * @param height how high they reach
   * @param pixels how many pixels changed
   */
  // The mask is as big as the picture and made once, here; nobody compares two patches.
  @SuppressWarnings("ArrayRecordComponent")
  record Patch(int[] mask, int left, int top, int width, int height, int pixels) {}

  /**
   * The patches where a repainted picture differs from its original, biggest first.
   *
   * @param first the original's pixels (RGB, row by row)
   * @param second the repainted picture's pixels
   * @param w the pictures' width
   * @param h their height
   * @param smallest the smallest patch worth keeping, as a share of the picture's pixels
   * @return the patches; none when too much of the picture changed
   */
  static List<Patch> find(
      final int[] first, final int[] second, final int w, final int h, final double smallest) {
    final int[] hot = dilate(erode(changed(first, second, w, h), w, h, SPECK), w, h, SPECK);
    int total = 0;
    for (final int pixel : hot) total += pixel;
    log.debug("{} of {} pixels changed", total, w * h);
    if (total > TOO_MUCH * w * h) return List.of();
    final int[] labels = new int[w * h];
    final int groups = label(dilate(hot, w, h, NEAR), w, h, labels);
    final int[] grown = dilate(hot, w, h, GROW);
    final List<Patch> patches = new ArrayList<>();
    for (int group = 1; group <= groups; group++) {
      patch(hot, grown, labels, group, w, h, smallest).ifPresent(patches::add);
    }
    log.debug("{} groups, {} of them patches", groups, patches.size());
    patches.sort(Comparator.comparingInt(Patch::pixels).reversed());
    return patches;
  }

  /** One group's patch, if it is big enough to see and small enough to be a detail. */
  private static Optional<Patch> patch(
      final int[] hot,
      final int[] grown,
      final int[] labels,
      final int group,
      final int w,
      final int h,
      final double smallest) {
    final int[] mask = new int[w * h];
    int pixels = 0;
    int left = w;
    int right = -1;
    int top = h;
    int bottom = -1;
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        final int i = y * w + x;
        if (labels[i] != group) continue;
        mask[i] = grown[i];
        if (hot[i] == 0) continue;
        pixels++;
        left = Math.min(left, x);
        right = Math.max(right, x);
        top = Math.min(top, y);
        bottom = Math.max(bottom, y);
      }
    }
    final int width = right - left + 1;
    final int height = bottom - top + 1;
    if (pixels < smallest * w * h || width > WIDEST * w || height > TALLEST * h) {
      return Optional.empty();
    }
    return Optional.of(new Patch(mask, left, top, width, height, pixels));
  }

  /** 1 for each pixel whose smoothed colour differs clearly between the two pictures. */
  static int[] changed(final int[] first, final int[] second, final int w, final int h) {
    final int[] most = new int[w * h];
    for (final int shift : CHANNELS) {
      final int[] a = smooth(channel(first, shift), w, h, SMOOTH);
      final int[] b = smooth(channel(second, shift), w, h, SMOOTH);
      for (int i = 0; i < most.length; i++) most[i] = Math.max(most[i], Math.abs(a[i] - b[i]));
    }
    final int[] hot = new int[w * h];
    for (int i = 0; i < hot.length; i++) hot[i] = most[i] > CLEARLY ? 1 : 0;
    return hot;
  }

  private static int[] channel(final int[] rgb, final int shift) {
    final int[] values = new int[rgb.length];
    for (int i = 0; i < rgb.length; i++) values[i] = rgb[i] >> shift & 0xff;
    return values;
  }

  /** Each value's mean over the square of {@code r} pixels to each side. */
  static int[] smooth(final int[] values, final int w, final int h, final int r) {
    final int[] sums = sums(values, w, h, r);
    final int[] out = new int[w * h];
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) out[y * w + x] = sums[y * w + x] / cells(x, y, w, h, r);
    }
    return out;
  }

  /** A mask's pixels whose whole square of {@code r} pixels to each side is set. */
  static int[] erode(final int[] mask, final int w, final int h, final int r) {
    final int[] sums = sums(mask, w, h, r);
    final int[] out = new int[w * h];
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        out[y * w + x] = sums[y * w + x] == cells(x, y, w, h, r) ? 1 : 0;
      }
    }
    return out;
  }

  /** A mask with every pixel set that has a set pixel within {@code r} pixels to each side. */
  static int[] dilate(final int[] mask, final int w, final int h, final int r) {
    final int[] sums = sums(mask, w, h, r);
    final int[] out = new int[w * h];
    for (int i = 0; i < out.length; i++) out[i] = sums[i] > 0 ? 1 : 0;
    return out;
  }

  /** How many pixels of the picture lie in the square of {@code r} to each side of one pixel. */
  static int cells(final int x, final int y, final int w, final int h, final int r) {
    return (Math.min(w, x + r + 1) - Math.max(0, x - r))
        * (Math.min(h, y + r + 1) - Math.max(0, y - r));
  }

  /** The sum of the values in the square of {@code r} to each side of every pixel. */
  static int[] sums(final int[] values, final int w, final int h, final int r) {
    final int across = w + 1;
    final int[] upTo = new int[across * (h + 1)];
    for (int y = 0; y < h; y++) {
      for (int x = 0; x < w; x++) {
        upTo[(y + 1) * across + x + 1] =
            values[y * w + x]
                + upTo[y * across + x + 1]
                + upTo[(y + 1) * across + x]
                - upTo[y * across + x];
      }
    }
    final int[] out = new int[w * h];
    for (int y = 0; y < h; y++) {
      final int y0 = Math.max(0, y - r);
      final int y1 = Math.min(h, y + r + 1);
      for (int x = 0; x < w; x++) {
        final int x0 = Math.max(0, x - r);
        final int x1 = Math.min(w, x + r + 1);
        out[y * w + x] =
            upTo[y1 * across + x1]
                - upTo[y0 * across + x1]
                - upTo[y1 * across + x0]
                + upTo[y0 * across + x0];
      }
    }
    return out;
  }

  /**
   * Numbers a mask's groups of touching pixels from 1.
   *
   * @param labels takes each pixel's group, 0 outside the mask
   * @return how many groups there are
   */
  static int label(final int[] mask, final int w, final int h, final int... labels) {
    int groups = 0;
    final Deque<Integer> todo = new ArrayDeque<>();
    for (int start = 0; start < mask.length; start++) {
      if (mask[start] == 0 || labels[start] != 0) continue;
      groups++;
      labels[start] = groups;
      todo.push(start);
      while (!todo.isEmpty()) {
        final int i = todo.pop();
        final int x = i % w;
        if (x > 0) join(mask, labels, i - 1, groups, todo);
        if (x < w - 1) join(mask, labels, i + 1, groups, todo);
        if (i / w > 0) join(mask, labels, i - w, groups, todo);
        if (i < w * (h - 1)) join(mask, labels, i + w, groups, todo);
      }
    }
    return groups;
  }

  private static void join(
      final int[] mask,
      final int[] labels,
      final int i,
      final int group,
      final Deque<Integer> todo) {
    if (mask[i] == 0 || labels[i] != 0) return;
    labels[i] = group;
    todo.push(i);
  }
}
