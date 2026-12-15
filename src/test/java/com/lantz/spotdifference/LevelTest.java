package com.lantz.spotdifference;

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
