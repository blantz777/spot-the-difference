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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Finished puzzles on disk, one folder each: {@code puzzle.json} (what it is and where its
 * differences are), {@code first.jpg} (the scene as painted) and {@code second.jpg} (the scene with
 * the differences).
 */
@Service
public class PuzzleStore {

  private static final Logger log = LoggerFactory.getLogger(PuzzleStore.class);
  private static final Pattern ID = Pattern.compile("[0-9a-f-]{36}");
  private static final String JSON = "puzzle.json";
  private static final String FIRST = "first.jpg";
  private static final String SECOND = "second.jpg";

  private final Path dir;
  private final ObjectMapper mapper;

  @Autowired
  public PuzzleStore(final SpotTheDifferenceProperties props) {
    this(Path.of(props.puzzlesDir()));
  }

  PuzzleStore(final Path dir) {
    this.dir = dir;
    this.mapper =
        new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
  }

  /**
   * Keeps a puzzle, new or changed.
   *
   * @param puzzle what it is and where its differences are
   * @param first the first picture's JPEG
   * @param second the second picture's JPEG
   */
  public void save(final Puzzle puzzle, final byte[] first, final byte[] second)
      throws IOException {
    final Path folder = dir.resolve(puzzle.id());
    Files.createDirectories(folder);
    Files.write(folder.resolve(FIRST), first);
    Files.write(folder.resolve(SECOND), second);
    // Written last: a puzzle is there once its description is.
    Files.write(folder.resolve(JSON), mapper.writeValueAsBytes(puzzle));
  }

  /** A kept puzzle. */
  public Optional<Puzzle> find(final String id) {
    if (!ID.matcher(id).matches()) return Optional.empty();
    return read(dir.resolve(id).resolve(JSON));
  }

  /** A kept puzzle's first picture, a JPEG. */
  public Optional<byte[]> first(final String id) {
    return file(id, FIRST);
  }

  /** A kept puzzle's second picture, a JPEG. */
  public Optional<byte[]> second(final String id) {
    return file(id, SECOND);
  }

  /** Every kept puzzle, newest first. */
  public List<Puzzle> all() {
    try (Stream<Path> folders = Files.list(dir)) {
      return folders
          .map(f -> read(f.resolve(JSON)))
          .flatMap(Optional::stream)
          .sorted(Comparator.comparing(Puzzle::created).reversed())
          .toList();
    } catch (NoSuchFileException e) {
      // No puzzle was kept yet.
      return List.of();
    } catch (IOException e) {
      log.warn("PuzzleStore: can't list {} -- {}", dir, e.toString());
      return List.of();
    }
  }

  /**
   * Removes a puzzle and its pictures.
   *
   * @return whether there was one
   */
  public boolean delete(final String id) throws IOException {
    if (find(id).isEmpty()) return false;
    final Path folder = dir.resolve(id);
    for (final String name : List.of(JSON, FIRST, SECOND))
      Files.deleteIfExists(folder.resolve(name));
    Files.deleteIfExists(folder);
    return true;
  }

  private Optional<byte[]> file(final String id, final String name) {
    if (find(id).isEmpty()) return Optional.empty();
    try {
      return Optional.of(Files.readAllBytes(dir.resolve(id).resolve(name)));
    } catch (IOException e) {
      log.warn("PuzzleStore: can't read {} of {} -- {}", name, id, e.toString());
      return Optional.empty();
    }
  }

  private Optional<Puzzle> read(final Path json) {
    try {
      return Optional.of(mapper.readValue(Files.readAllBytes(json), Puzzle.class));
    } catch (NoSuchFileException e) {
      return Optional.empty();
    } catch (IOException e) {
      log.warn("PuzzleStore: can't read {} -- {}", json, e.toString());
      return Optional.empty();
    }
  }
}
