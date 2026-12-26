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

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A puzzle's second picture as it is put together: the first picture, with one patch after another
 * pasted in from the painter's changed pictures. Outside the patches the two stay the same pixel
 * for pixel, so the only differences are the ones the puzzle knows about.
 */
final class Assembly {

  /**
   * No difference comes closer than this to another (pixels to each side of a patch): just past
   * where a patch fades out, so two never blend into each other, and near enough that a big
   * difference doesn't shut out the things beside it.
   */
  static final int APART = 8;

  /** A patch fades into the picture over this many pixels to each side of its edge. */
  static final int FEATHER = 6;

  /** The smallest ring drawn round a found difference, in pixels. */
  static final int SMALLEST_RING = 34;

  /** How far a ring reaches past the difference it is drawn round. */
  static final int RING_MARGIN = 8;

  private static final Logger log = LoggerFactory.getLogger(Assembly.class);
  private static final int[] CHANNELS = {16, 8, 0};
  private static final int OPAQUE = 255;

  private final int w;
  private final int h;
  private final double smallest;
  private final int[] first;
  private final int[] second;
  private final int[] taken;
  private final List<Spot> spots = new ArrayList<>();

  /**
   * Starts a puzzle from its first picture.
   *
   * @param picture the scene
   * @param smallest the smallest difference worth keeping, as a share of the picture's pixels
   */
  Assembly(final BufferedImage picture, final double smallest) {
    this.w = picture.getWidth();
    this.h = picture.getHeight();
    this.smallest = smallest;
    this.first = picture.getRGB(0, 0, w, h, null, 0, w);
    this.second = first.clone();
    this.taken = new int[w * h];
  }

  /**
   * Takes differences from a picture the painter changed.
   *
   * @param changed the scene painted again with something changed; one of another size is left out
   * @param most how many differences to take from it at most
   * @return how many were taken: those big enough, biggest first, that keep clear of the ones
   *     already there
   */
  int add(final BufferedImage changed, final int most) {
    return add(changed, most, false);
  }

  /**
   * Takes differences from a picture the painter changed.
   *
   * @param changed the scene painted again with something changed; one of another size is left out
   * @param most how many differences to take from it at most
   * @param alone whether to take nothing when the picture differs in more than one place: asked to
   *     take one thing away, the painter may take others or parts of them too, and none of those
   *     places can be told from the one asked for
   * @return how many were taken: those big enough, biggest first, that keep clear of the ones
   *     already there
   */
  int add(final BufferedImage changed, final int most, final boolean alone) {
    if (changed.getWidth() != w || changed.getHeight() != h) return 0;
    final int[] pixels = changed.getRGB(0, 0, w, h, null, 0, w);
    final List<Differences.Patch> patches = Differences.find(first, pixels, w, h, smallest);
    if (alone && patches.size() > 1) return 0;
    int added = 0;
    for (final Differences.Patch patch : patches) {
      if (added >= most) break;
      if (crowded(patch.mask())) continue;
      paste(patch.mask(), pixels);
      spots.add(spot(patch));
      added++;
    }
    log.debug("A changed picture: {} places differ, {} taken", patches.size(), added);
    return added;
  }

  /** Where the differences are, in the order they were taken. */
  List<Spot> spots() {
    return List.copyOf(spots);
  }

  /** The first picture: the scene as it was painted. */
  BufferedImage first() {
    return image(first);
  }

  /** The second picture: the scene with the differences pasted in. */
  BufferedImage second() {
    return image(second);
  }

  private boolean crowded(final int... mask) {
    for (int i = 0; i < mask.length; i++) {
      if (mask[i] != 0 && taken[i] != 0) return true;
    }
    return false;
  }

  private void paste(final int[] mask, final int... pixels) {
    final int[] near = Differences.dilate(mask, w, h, APART);
    for (int i = 0; i < near.length; i++) taken[i] |= near[i];
    final int[] solid = new int[w * h];
    for (int i = 0; i < solid.length; i++) solid[i] = mask[i] * OPAQUE;
    final int[] soft = Differences.smooth(solid, w, h, FEATHER);
    for (int i = 0; i < soft.length; i++) {
      // Fully the changed picture inside the patch, fading out across its edge.
      final int alpha = Math.min(OPAQUE, soft[i] * 2);
      int mixed = 0;
      for (final int shift : CHANNELS) {
        final int from = second[i] >> shift & 0xff;
        final int to = pixels[i] >> shift & 0xff;
        mixed |= ((from * (OPAQUE - alpha) + to * alpha) / OPAQUE) << shift;
      }
      second[i] = mixed;
    }
  }

  private Spot spot(final Differences.Patch patch) {
    final double reach =
        Math.max(SMALLEST_RING, Math.max(patch.width(), patch.height()) / 2.0 + RING_MARGIN);
    return new Spot(
        round((patch.left() + patch.width() / 2.0) / w),
        round((patch.top() + patch.height() / 2.0) / h),
        round(reach / w));
  }

  private static double round(final double value) {
    return Math.round(value * 10_000) / 10_000.0;
  }

  private BufferedImage image(final int... pixels) {
    final BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
    image.setRGB(0, 0, w, h, pixels, 0, w);
    return image;
  }
}
