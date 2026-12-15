package com.lantz.spotdifference;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PuzzleStoreTest {

  @TempDir Path dir;

  private PuzzleStore store() {
    return new PuzzleStore(dir.resolve("puzzles"));
  }

  @Test
  void keepsAPuzzleWithBothPictures() throws IOException {
    final Puzzle puzzle = Samples.puzzle(Samples.ID, "Title");
    store().save(puzzle, new byte[] {1}, new byte[] {2, 3});
    assertThat(store().find(Samples.ID)).contains(puzzle);
    assertThat(store().first(Samples.ID)).hasValue(new byte[] {1});
    assertThat(store().second(Samples.ID)).hasValue(new byte[] {2, 3});
    assertThat(dir.resolve("puzzles").resolve(Samples.ID))
        .isDirectoryContaining("glob:**/first.jpg")
        .isDirectoryContaining("glob:**/second.jpg");
    assertThat(Files.readString(dir.resolve("puzzles").resolve(Samples.ID).resolve("puzzle.json")))
        .contains("\"created\":\"2026-12-14T12:00:00Z\"")
        .contains("\"spots\":[{\"x\":0.25,\"y\":0.5,\"r\":0.1}]");
  }

  @Test
  void aPuzzleKnowsItsDayAndItsDifferences() {
    final Puzzle made = Samples.puzzle(Samples.ID, "Title");
    assertThat(made.daily()).isFalse();
    assertThat(Samples.daily(Samples.OTHER, "2026-12-15").daily()).isTrue();
    final Puzzle found = made.with(List.of(new Spot(0.1, 0.2, 0.3), new Spot(0.4, 0.5, 0.6)));
    assertThat(found)
        .isEqualTo(
            new Puzzle(
                Samples.ID,
                "farm",
                "easy",
                "Title",
                "",
                List.of(new Spot(0.1, 0.2, 0.3), new Spot(0.4, 0.5, 0.6)),
                Samples.NOW));
  }

  @Test
  void theSettingsNameTheFolder() throws IOException {
    final PuzzleStore fromProps =
        new PuzzleStore(Samples.props("http://x", dir.resolve("p").toString()));
    fromProps.save(Samples.puzzle(Samples.ID, "T"), new byte[] {1}, new byte[] {2});
    assertThat(dir.resolve("p").resolve(Samples.ID).resolve("puzzle.json")).exists();
  }

  @Test
  void nothingIsFoundForAnUnknownOrOddId() throws IOException {
    assertThat(store().all()).isEmpty();
    assertThat(store().find(Samples.ID)).isEmpty();
    assertThat(store().find("../" + Samples.ID)).isEmpty();
    assertThat(store().first(Samples.ID)).isEmpty();
    assertThat(store().second("nope")).isEmpty();
    assertThat(store().delete(Samples.ID)).isFalse();
  }

  @Test
  void listsNewestFirstAndSkipsWhatItCantRead() throws IOException {
    final Puzzle older = Samples.puzzle(Samples.ID, "Older");
    final Puzzle newer = Samples.daily(Samples.OTHER, "2026-12-15");
    store().save(older, new byte[] {1}, new byte[] {2});
    store().save(newer, new byte[] {1}, new byte[] {2});
    Files.createDirectories(dir.resolve("puzzles").resolve("empty"));
    final Path broken = dir.resolve("puzzles").resolve("2f8fad5b-d9cb-469f-a165-70867728950e");
    Files.createDirectories(broken);
    Files.writeString(broken.resolve("puzzle.json"), "{not json");
    assertThat(store().all()).containsExactly(newer, older);
    assertThat(store().find(broken.getFileName().toString())).isEmpty();
  }

  @Test
  void aMissingPictureIsNoPicture() throws IOException {
    store().save(Samples.puzzle(Samples.ID, "T"), new byte[] {1}, new byte[] {2});
    Files.delete(dir.resolve("puzzles").resolve(Samples.ID).resolve("first.jpg"));
    assertThat(store().first(Samples.ID)).isEmpty();
    assertThat(store().second(Samples.ID)).isPresent();
  }

  @Test
  void aFolderThatIsAFileListsNothing() throws IOException {
    Files.writeString(dir.resolve("puzzles"), "a file");
    assertThat(store().all()).isEmpty();
  }

  @Test
  void deletesAPuzzleAndItsFolder() throws IOException {
    store().save(Samples.puzzle(Samples.ID, "T"), new byte[] {1}, new byte[] {2});
    assertThat(store().delete(Samples.ID)).isTrue();
    assertThat(dir.resolve("puzzles").resolve(Samples.ID)).doesNotExist();
    assertThat(store().all()).isEmpty();
    assertThat(store().delete(Samples.ID)).isFalse();
  }
}
