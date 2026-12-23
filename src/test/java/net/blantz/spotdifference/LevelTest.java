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

import org.junit.jupiter.api.Test;

class LevelTest {

  @Test
  void aHarderLevelHasMoreAndSmallerDifferences() {
    assertThat(Level.EASY.differences()).isEqualTo(4);
    assertThat(Level.MEDIUM.differences()).isEqualTo(6);
    assertThat(Level.HARD.differences()).isEqualTo(8);
    assertThat(Level.EASY.smallest()).isEqualTo(0.0018);
    assertThat(Level.MEDIUM.smallest()).isEqualTo(0.0010);
    assertThat(Level.HARD.smallest()).isEqualTo(0.0005);
  }

  @Test
  void isNamedForThePage() {
    assertThat(Level.EASY.id()).isEqualTo("easy");
    assertThat(Level.HARD.id()).isEqualTo("hard");
    assertThat(Level.MEDIUM.label()).isEqualTo("Medium");
    assertThat(Level.MEDIUM.hint()).isEqualTo("Six differences, some of them small.");
  }

  @Test
  void isFoundByItsId() {
    assertThat(Level.of("easy")).contains(Level.EASY);
    assertThat(Level.of("hard")).contains(Level.HARD);
    assertThat(Level.of("EASY")).isEmpty();
    assertThat(Level.of("")).isEmpty();
  }
}
