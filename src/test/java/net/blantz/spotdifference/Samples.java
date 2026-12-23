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

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;
import javax.imageio.ImageIO;

/** Test pictures and puzzles. */
final class Samples {

  static final String ID = "0f8fad5b-d9cb-469f-a165-70867728950e";
  static final String OTHER = "1f8fad5b-d9cb-469f-a165-70867728950e";
  static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");

  /** The size of a test scene. */
  static final int W = 200;

  static final int H = 150;

  /** A test scene's one colour, and the colour of what is changed in it. */
  static final int GROUND = 0x141414;

  static final int PAINT = 0xdcdcdc;

  private Samples() {}

  /** A plain dark scene. */
  static BufferedImage scene() {
    return plain(W, H);
  }

  static BufferedImage plain(final int width, final int height) {
    final BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = image.createGraphics();
    g.setColor(new Color(GROUND));
    g.fillRect(0, 0, width, height);
    g.dispose();
    return image;
  }

  /** A copy of a picture with a light rectangle painted into it. */
  static BufferedImage with(
      final BufferedImage picture, final int x, final int y, final int width, final int height) {
    final BufferedImage copy =
        new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = copy.createGraphics();
    g.drawImage(picture, 0, 0, null);
    g.setColor(new Color(PAINT));
    g.fillRect(x, y, width, height);
    g.dispose();
    return copy;
  }

  static int[] pixels(final BufferedImage picture) {
    return picture.getRGB(
        0, 0, picture.getWidth(), picture.getHeight(), null, 0, picture.getWidth());
  }

  static byte[] png(final BufferedImage picture) {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    try {
      ImageIO.write(picture, "png", out);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return out.toByteArray();
  }

  static Puzzle puzzle(final String id, final String title) {
    return new Puzzle(id, "farm", "easy", title, "", List.of(new Spot(0.25, 0.5, 0.1)), NOW);
  }

  /** The puzzle of a day. */
  static Puzzle daily(final String id, final String day) {
    return new Puzzle(
        id,
        "beach",
        "hard",
        "",
        day,
        List.of(new Spot(0.5, 0.5, 0.1)),
        Instant.parse(day + "T05:05:00Z"));
  }

  static SpotTheDifferenceProperties props(final String url, final String dir) {
    return new SpotTheDifferenceProperties(url, 5, 320, 240, dir, 3, 2, 2);
  }
}
