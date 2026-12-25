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

import java.util.List;
import org.junit.jupiter.api.Test;

class ScenesTest {

  @Test
  void offersThirtyEightScenesEachWithTwelveChanges() {
    // Not a multiple of three, the number of levels: a scene then comes round at every level.
    assertThat(Scenes.all()).hasSize(38);
    assertThat(Scenes.all().stream().map(Scene::id))
        .doesNotHaveDuplicates()
        .startsWith("farm", "beach", "playground", "space", "sea", "toys", "garden", "winter")
        .endsWith("art", "spooky");
    assertThat(Scenes.all().stream().map(Scene::label)).doesNotHaveDuplicates();
    assertThat(Scenes.all().stream().map(Scene::prompt)).doesNotHaveDuplicates();
    for (final Scene scene : Scenes.all()) {
      assertThat(scene.id()).matches("[a-z]+");
      assertThat(scene.label()).isNotBlank();
      assertThat(scene.emoji()).isNotBlank();
      assertThat(scene.prompt()).endsWith(".");
      assertThat(scene.changes()).hasSize(12).doesNotHaveDuplicates();
      assertThat(scene.changes()).allSatisfy(change -> assertThat(change).endsWith("."));
    }
  }

  @Test
  void findsASceneByItsId() {
    assertThat(Scenes.find("sea").orElseThrow().label()).isEqualTo("Under the sea");
    assertThat(Scenes.find("moon")).isEmpty();
  }

  @Test
  void asksThePainterInTheSameStyleEveryTime() {
    final Scene farm = Scenes.find("farm").orElseThrow();
    assertThat(Scenes.prompt(farm))
        .startsWith("A busy farmyard seen from the front:")
        .endsWith("a windmill on a hill." + Scenes.STYLE);
    assertThat(Scenes.STYLE).contains("flat bright colours").contains("no words");
    assertThat(Scenes.change("the tractor is blue."))
        .isEqualTo(Scenes.KEEP + "the tractor is blue.")
        .startsWith("Keep this picture exactly as it is")
        .endsWith("Change only one thing: the tractor is blue.");
  }

  @Test
  void aPuzzlesSeedPutsTheChangesInItsOwnOrder() {
    final Scene farm = Scenes.find("farm").orElseThrow();
    final List<String> one = Scenes.shuffled(farm, 1);
    assertThat(one).hasSize(16).doesNotHaveDuplicates();
    assertThat(one.subList(0, 12)).containsExactlyInAnyOrderElementsOf(farm.changes());
    assertThat(one.subList(0, 12)).isNotEqualTo(farm.changes());
    // The changes that fit any scene come last, in their own order.
    assertThat(one.subList(12, 16)).isEqualTo(Scenes.EXTRAS);
    assertThat(Scenes.EXTRAS.get(0))
        .isEqualTo("add a small red ladybug in the bottom left corner of the picture.");
    assertThat(Scenes.shuffled(farm, 1)).isEqualTo(one);
    assertThat(Scenes.shuffled(farm, 2)).isNotEqualTo(one);
    // The scene's own list stays as it is.
    assertThat(farm.changes().get(0)).isEqualTo("the tractor is blue instead of green.");
  }
}
