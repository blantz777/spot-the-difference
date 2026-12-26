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
import org.junit.jupiter.api.Test;

class AssemblyTest {

  private static final double ANY = 0.001;
  private static final int GROUND = 0xff000000 | Samples.GROUND;
  private static final int PAINT = 0xff000000 | Samples.PAINT;

  @Test
  void pastesWhatChangedAndKeepsTheRest() {
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assertThat(assembly.add(Samples.with(Samples.scene(), 50, 40, 30, 20), 2)).isEqualTo(1);

    final BufferedImage second = assembly.second();
    assertThat(second.getWidth()).isEqualTo(Samples.W);
    assertThat(second.getHeight()).isEqualTo(Samples.H);
    assertThat(second.getType()).isEqualTo(BufferedImage.TYPE_INT_RGB);
    assertThat(second.getRGB(65, 50)).isEqualTo(PAINT);
    assertThat(second.getRGB(50, 40)).isEqualTo(PAINT);
    assertThat(second.getRGB(79, 59)).isEqualTo(PAINT);
    assertThat(second.getRGB(45, 50)).isEqualTo(GROUND);
    assertThat(second.getRGB(150, 120)).isEqualTo(GROUND);
    assertThat(second.getRGB(0, 0)).isEqualTo(GROUND);
    // The first picture is the scene, untouched.
    assertThat(Samples.pixels(assembly.first())).containsOnly(GROUND);
    assertThat(assembly.spots()).containsExactly(new Spot(0.325, 0.3333, 0.17));
  }

  @Test
  void theSecondPictureDiffersOnlyInsideThePatch() {
    // The changed picture is another colour everywhere a little, and clearly in one place.
    final BufferedImage scene = Samples.scene();
    final BufferedImage changed = Samples.with(scene, 50, 40, 30, 20);
    for (int x = 0; x < Samples.W; x++) changed.setRGB(x, 140, 0x202020);
    final Assembly assembly = new Assembly(scene, ANY);
    assertThat(assembly.add(changed, 1)).isEqualTo(1);
    final int[] second = Samples.pixels(assembly.second());
    for (int y = 0; y < Samples.H; y++) {
      for (int x = 0; x < Samples.W; x++) {
        final boolean near = x >= 28 && x < 102 && y >= 18 && y < 82;
        if (!near) assertThat(second[y * Samples.W + x]).as("%d,%d", x, y).isEqualTo(GROUND);
      }
    }
  }

  @Test
  void aPatchFadesOutAcrossItsEdge() {
    // A changed picture light all over, of which only the patch is taken: past the patch's edge
    // (14 pixels from the rectangle) the light fades into the scene.
    final BufferedImage scene = Samples.scene();
    final BufferedImage changed = Samples.with(scene, 50, 40, 30, 20);
    final BufferedImage halo = Samples.with(changed, 20, 49, 30, 1);
    final Assembly assembly = new Assembly(scene, ANY);
    assertThat(assembly.add(halo, 1)).isEqualTo(1);
    final BufferedImage second = assembly.second();
    // Well inside the patch the changed picture shows fully, the halo's line included.
    assertThat(second.getRGB(44, 49)).isEqualTo(PAINT);
    final int edge = second.getRGB(34, 49) & 0xff;
    assertThat(edge).isBetween(0x15, 0xdb);
    assertThat(second.getRGB(34, 49)).isEqualTo(0xff000000 | edge << 16 | edge << 8 | edge);
    assertThat(second.getRGB(28, 49)).isEqualTo(GROUND);
  }

  @Test
  void takesTheBiggestFirstAndNoMoreThanAsked() {
    final BufferedImage changed =
        Samples.with(Samples.with(Samples.scene(), 20, 20, 20, 20), 120, 80, 40, 30);
    final Assembly one = new Assembly(Samples.scene(), ANY);
    assertThat(one.add(changed, 1)).isEqualTo(1);
    assertThat(one.spots()).containsExactly(new Spot(0.7, 0.6333, 0.17));
    assertThat(one.second().getRGB(140, 95)).isEqualTo(PAINT);
    assertThat(one.second().getRGB(30, 30)).isEqualTo(GROUND);

    final Assembly both = new Assembly(Samples.scene(), ANY);
    assertThat(both.add(changed, 2)).isEqualTo(2);
    assertThat(both.spots()).hasSize(2);
    assertThat(both.second().getRGB(30, 30)).isEqualTo(PAINT);

    assertThat(new Assembly(Samples.scene(), ANY).add(changed, 0)).isZero();
  }

  @Test
  void aBigDifferenceGetsARingItsOwnSize() {
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assembly.add(Samples.with(Samples.scene(), 20, 30, 60, 40), 1);
    // 64 wide and 44 high: half the longer side, and the margin.
    assertThat(assembly.spots()).containsExactly(new Spot(0.25, 0.3333, 0.2));
    final Assembly tall = new Assembly(Samples.scene(), ANY);
    tall.add(Samples.with(Samples.scene(), 20, 30, 10, 76), 1);
    assertThat(tall.spots()).containsExactly(new Spot(0.125, 0.4533, 0.24));
  }

  @Test
  void aNeighbourJustClearOfADifferenceIsTaken() {
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assertThat(assembly.add(Samples.with(Samples.scene(), 50, 40, 30, 20), 2)).isEqualTo(1);
    // One pixel further than the nearest that is refused.
    assertThat(assembly.add(Samples.with(Samples.scene(), 116, 40, 20, 20), 2)).isEqualTo(1);
    assertThat(assembly.second().getRGB(126, 50)).isEqualTo(PAINT);
    assertThat(assembly.second().getRGB(65, 50)).isEqualTo(PAINT);
  }

  @Test
  void aPictureThatDiffersInMorePlacesThanTheOneWantedGivesNothing() {
    final BufferedImage spilled =
        Samples.with(Samples.with(Samples.scene(), 20, 20, 20, 20), 120, 80, 40, 30);
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assertThat(assembly.add(spilled, 2, true)).isZero();
    assertThat(assembly.spots()).isEmpty();
    assertThat(assembly.second().getRGB(140, 95)).isEqualTo(GROUND);
    assertThat(assembly.second().getRGB(30, 30)).isEqualTo(GROUND);
    // One place alone is the one asked for.
    assertThat(assembly.add(Samples.with(Samples.scene(), 20, 20, 20, 20), 2, true)).isEqualTo(1);
    assertThat(assembly.second().getRGB(30, 30)).isEqualTo(PAINT);
    // Asked without the condition, both places are taken.
    assertThat(new Assembly(Samples.scene(), ANY).add(spilled, 2, false)).isEqualTo(2);
  }

  @Test
  void differencesKeepClearOfEachOther() {
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assertThat(assembly.add(Samples.with(Samples.scene(), 50, 40, 30, 20), 2)).isEqualTo(1);
    // The same place again, and one whose patch would come within APART of the first.
    assertThat(assembly.add(Samples.with(Samples.scene(), 50, 40, 30, 20), 2)).isZero();
    assertThat(assembly.add(Samples.with(Samples.scene(), 115, 40, 20, 20), 2)).isZero();
    assertThat(assembly.second().getRGB(125, 50)).isEqualTo(GROUND);
    // Far enough away.
    assertThat(assembly.add(Samples.with(Samples.scene(), 150, 40, 20, 20), 2)).isEqualTo(1);
    assertThat(assembly.spots()).hasSize(2);
    assertThat(assembly.second().getRGB(160, 50)).isEqualTo(PAINT);
    assertThat(assembly.second().getRGB(65, 50)).isEqualTo(PAINT);
  }

  @Test
  void aCrowdedPlaceIsPassedOverForTheNext() {
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assembly.add(Samples.with(Samples.scene(), 120, 80, 40, 30), 1);
    // The bigger change is where one is already; the smaller is taken instead.
    final BufferedImage changed =
        Samples.with(Samples.with(Samples.scene(), 20, 20, 20, 20), 120, 80, 40, 30);
    assertThat(assembly.add(changed, 1)).isEqualTo(1);
    assertThat(assembly.spots()).hasSize(2);
    assertThat(assembly.spots().get(1)).isEqualTo(new Spot(0.15, 0.2, 0.17));
  }

  @Test
  void aPictureOfAnotherSizeIsLeftOut() {
    final Assembly assembly = new Assembly(Samples.scene(), ANY);
    assertThat(
            assembly.add(Samples.with(Samples.plain(Samples.W + 16, Samples.H), 50, 40, 30, 20), 2))
        .isZero();
    assertThat(
            assembly.add(Samples.with(Samples.plain(Samples.W, Samples.H + 16), 50, 40, 30, 20), 2))
        .isZero();
    assertThat(assembly.spots()).isEmpty();
  }

  @Test
  void theLevelSaysHowSmallADifferenceMayBe() {
    final BufferedImage changed = Samples.with(Samples.scene(), 50, 40, 6, 6);
    assertThat(new Assembly(Samples.scene(), 0.01).add(changed, 1)).isZero();
    assertThat(new Assembly(Samples.scene(), 0.0005).add(changed, 1)).isEqualTo(1);
  }
}
