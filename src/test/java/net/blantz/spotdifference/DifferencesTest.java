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

import java.awt.image.BufferedImage;
import java.util.List;
import org.junit.jupiter.api.Test;

class DifferencesTest {

  private static final double ANY = 0.001;

  private static List<Differences.Patch> find(final BufferedImage changed, final double smallest) {
    return Differences.find(
        Samples.pixels(Samples.scene()), Samples.pixels(changed), Samples.W, Samples.H, smallest);
  }

  @Test
  void sumsTheSquareRoundEachPixelCutOffAtTheEdges() {
    final int[] values = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    assertThat(Differences.sums(values, 3, 3, 0)).containsExactly(values);
    assertThat(Differences.sums(values, 3, 3, 1))
        .containsExactly(12, 21, 16, 27, 45, 33, 24, 39, 28);
    // Not square: two rows of three.
    assertThat(Differences.sums(new int[] {1, 2, 3, 4, 5, 6}, 3, 2, 1))
        .containsExactly(12, 21, 16, 12, 21, 16);
  }

  @Test
  void countsThePixelsOfASquareInsideThePicture() {
    assertThat(Differences.cells(0, 0, 3, 3, 1)).isEqualTo(4);
    assertThat(Differences.cells(1, 1, 3, 3, 1)).isEqualTo(9);
    assertThat(Differences.cells(2, 1, 3, 3, 1)).isEqualTo(6);
    assertThat(Differences.cells(1, 0, 4, 2, 1)).isEqualTo(6);
    assertThat(Differences.cells(3, 1, 4, 2, 2)).isEqualTo(6);
  }

  @Test
  void smoothsToTheMeanOfTheSquare() {
    assertThat(Differences.smooth(new int[] {0, 0, 0, 0, 90, 0, 0, 0, 0}, 3, 3, 1))
        .containsExactly(22, 15, 22, 15, 10, 15, 22, 15, 22);
    assertThat(Differences.smooth(new int[] {7, 7, 7, 7}, 2, 2, 3)).containsExactly(7, 7, 7, 7);
  }

  @Test
  void dilatingSpreadsAndErodingShrinks() {
    final int[] dot = new int[25];
    dot[12] = 1;
    final int[] block = Differences.dilate(dot, 5, 5, 1);
    assertThat(block)
        .containsExactly(0, 0, 0, 0, 0, 0, 1, 1, 1, 0, 0, 1, 1, 1, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 0);
    assertThat(Differences.erode(block, 5, 5, 1)).containsExactly(dot);
    // A full mask stays full: at the edges only the pixels inside the picture count.
    final int[] full = new int[25];
    java.util.Arrays.fill(full, 1);
    assertThat(Differences.erode(full, 5, 5, 2)).containsExactly(full);
    assertThat(Differences.dilate(new int[25], 5, 5, 2)).containsOnly(0);
  }

  @Test
  void numbersGroupsOfTouchingPixels() {
    final int[] mask = {
      1, 1, 0, 0, 1,
      0, 1, 0, 0, 0,
      1, 0, 0, 1, 1,
      0, 0, 0, 1, 0
    };
    final int[] labels = new int[20];
    assertThat(Differences.label(mask, 5, 4, labels)).isEqualTo(4);
    // Touching at a corner is not touching, and a row's end doesn't touch the next row's start.
    assertThat(labels).containsExactly(1, 1, 0, 0, 2, 0, 1, 0, 0, 0, 3, 0, 0, 4, 4, 0, 0, 0, 4, 0);
  }

  @Test
  void numbersAGroupThatWindsEveryWay() {
    final int[] mask = {
      0, 1, 1,
      1, 1, 0,
      1, 0, 0,
      1, 1, 1
    };
    final int[] labels = new int[12];
    assertThat(Differences.label(mask, 3, 4, labels)).isEqualTo(1);
    assertThat(labels).containsExactly(mask);
  }

  @Test
  void aPixelChangedWhenAnyChannelDiffersClearly() {
    final int[] first = new int[100];
    for (final int shift : new int[] {16, 8, 0}) {
      final int[] clearly = new int[100];
      java.util.Arrays.fill(clearly, (Differences.CLEARLY + 1) << shift);
      assertThat(Differences.changed(first, clearly, 10, 10)).containsOnly(1);
      assertThat(Differences.changed(clearly, first, 10, 10)).containsOnly(1);
      final int[] barely = new int[100];
      java.util.Arrays.fill(barely, Differences.CLEARLY << shift);
      assertThat(Differences.changed(first, barely, 10, 10)).containsOnly(0);
    }
  }

  @Test
  void findsTheOnePlaceThatChanged() {
    final List<Differences.Patch> patches =
        find(Samples.with(Samples.scene(), 50, 40, 30, 20), ANY);
    assertThat(patches).hasSize(1);
    final Differences.Patch patch = patches.get(0);
    // Smoothing carries the change two pixels past the rectangle.
    assertThat(patch.left()).isEqualTo(48);
    assertThat(patch.top()).isEqualTo(38);
    assertThat(patch.width()).isEqualTo(34);
    assertThat(patch.height()).isEqualTo(24);
    assertThat(patch.pixels()).isBetween(30 * 20, 34 * 24);
    // The patch reaches a little past what changed, and no further.
    assertThat(patch.mask()[50 * Samples.W + 65]).isEqualTo(1);
    assertThat(patch.mask()[50 * Samples.W + 48 - Differences.GROW]).isEqualTo(1);
    assertThat(patch.mask()[50 * Samples.W + 47 - Differences.GROW]).isZero();
    assertThat(patch.mask()[(38 - Differences.GROW) * Samples.W + 65]).isEqualTo(1);
    assertThat(patch.mask()[(37 - Differences.GROW) * Samples.W + 65]).isZero();
    assertThat(patch.mask()[120 * Samples.W + 150]).isZero();
  }

  /** The patches of a plain picture with one light rectangle painted into it at (20, 20). */
  private static List<Differences.Patch> found(
      final int w, final int h, final int width, final int height, final double smallest) {
    final BufferedImage plain = Samples.plain(w, h);
    return Differences.find(
        Samples.pixels(plain),
        Samples.pixels(Samples.with(plain, 20, 20, width, height)),
        w,
        h,
        smallest);
  }

  @Test
  void numbersAGroupReachedOnlyByGoingUp() {
    final int[] mask = {
      1, 0, 1,
      1, 1, 1
    };
    final int[] labels = new int[6];
    assertThat(Differences.label(mask, 3, 2, labels)).isEqualTo(1);
    assertThat(labels).containsExactly(mask);
  }

  @Test
  void exactlyAsMuchChangeAsAllowedIsStillAChange() {
    // A rectangle changes its pixels and two more to each side, less eight at each corner:
    // 28 x 44 - 32 is 1,200 of 10,000 pixels, which is TOO_MUCH to the pixel.
    assertThat(found(100, 100, 24, 40, 0))
        .hasSize(1)
        .first()
        .extracting(Differences.Patch::pixels)
        .isEqualTo(1200);
    assertThat(found(100, 100, 25, 40, 0)).isEmpty();
  }

  @Test
  void aPatchExactlyAsSmallWideOrTallAsAllowedIsKept() {
    // 784 changed pixels of 128 x 64.
    assertThat(found(128, 64, 30, 20, 784 / 8192.0)).hasSize(1);
    assertThat(found(128, 64, 30, 20, 785 / 8192.0)).isEmpty();
    // 90 of 200 pixels wide is WIDEST, 88 of 160 tall is TALLEST.
    assertThat(found(200, 160, 86, 10, 0))
        .hasSize(1)
        .first()
        .extracting(Differences.Patch::width)
        .isEqualTo(90);
    assertThat(found(200, 160, 87, 10, 0)).isEmpty();
    assertThat(found(200, 160, 10, 84, 0))
        .hasSize(1)
        .first()
        .extracting(Differences.Patch::height)
        .isEqualTo(88);
    assertThat(found(200, 160, 10, 85, 0)).isEmpty();
  }

  @Test
  void nothingChangedIsNoPatch() {
    assertThat(find(Samples.scene(), 0)).isEmpty();
  }

  @Test
  void placesFarApartAreSeparateBiggestFirst() {
    final BufferedImage changed =
        Samples.with(Samples.with(Samples.scene(), 20, 20, 20, 20), 120, 80, 40, 30);
    final List<Differences.Patch> patches = find(changed, ANY);
    assertThat(patches).hasSize(2);
    assertThat(patches.get(0).left()).isEqualTo(118);
    assertThat(patches.get(0).width()).isEqualTo(44);
    assertThat(patches.get(1).left()).isEqualTo(18);
    assertThat(patches.get(0).pixels()).isGreaterThan(patches.get(1).pixels());
    // Each patch's mask is its own.
    assertThat(patches.get(0).mask()[30 * Samples.W + 30]).isZero();
    assertThat(patches.get(1).mask()[30 * Samples.W + 30]).isEqualTo(1);
    assertThat(patches.get(1).mask()[95 * Samples.W + 140]).isZero();
  }

  @Test
  void placesCloseTogetherAreOne() {
    // The gap is 28 pixels: each reaches two past its edge, and NEAR more to each side.
    final BufferedImage changed =
        Samples.with(Samples.with(Samples.scene(), 20, 20, 20, 20), 68, 20, 20, 20);
    final List<Differences.Patch> patches = find(changed, ANY);
    assertThat(patches).hasSize(1);
    assertThat(patches.get(0).left()).isEqualTo(18);
    assertThat(patches.get(0).width()).isEqualTo(72);
    // A gap of 38 is too far.
    assertThat(
            find(Samples.with(Samples.with(Samples.scene(), 20, 20, 20, 20), 78, 20, 20, 20), ANY))
        .hasSize(2);
  }

  @Test
  void aSpeckOrAThinLineIsNoPatch() {
    assertThat(find(Samples.with(Samples.scene(), 50, 40, 2, 2), 0)).isEmpty();
    assertThat(find(Samples.with(Samples.scene(), 50, 40, 60, 1), 0)).isEmpty();
  }

  @Test
  void aPatchTooSmallForTheLevelIsLeftOut() {
    final BufferedImage changed = Samples.with(Samples.scene(), 50, 40, 30, 20);
    final int pixels = find(changed, 0).get(0).pixels();
    final double share = pixels / (double) (Samples.W * Samples.H);
    assertThat(find(changed, share)).hasSize(1);
    assertThat(find(changed, share + 0.00001)).isEmpty();
  }

  @Test
  void aPatchTooWideOrTooTallIsNoDetail() {
    // 45% of 200 wide is 90, 55% of 150 tall is 82.5; each patch is four more than its rectangle.
    assertThat(find(Samples.with(Samples.scene(), 20, 40, 86, 10), ANY)).hasSize(1);
    assertThat(find(Samples.with(Samples.scene(), 20, 40, 87, 10), ANY)).isEmpty();
    assertThat(find(Samples.with(Samples.scene(), 20, 20, 10, 78), ANY)).hasSize(1);
    assertThat(find(Samples.with(Samples.scene(), 20, 20, 10, 79), ANY)).isEmpty();
  }

  @Test
  void whenTooMuchChangedNothingIsKept() {
    // Four patches of 34 by 24 are under 12% of the picture's 30000 pixels; a fifth is over.
    BufferedImage changed = Samples.scene();
    changed = Samples.with(changed, 10, 10, 30, 20);
    changed = Samples.with(changed, 110, 10, 30, 20);
    changed = Samples.with(changed, 10, 100, 30, 20);
    changed = Samples.with(changed, 110, 100, 30, 20);
    assertThat(find(changed, ANY)).hasSize(4);
    assertThat(find(Samples.with(changed, 160, 55, 30, 20), ANY)).isEmpty();
  }
}
