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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class PicturesTest {

  @Test
  void readsAPictureAsPlainRgb() throws IOException {
    final BufferedImage clear = new BufferedImage(6, 4, BufferedImage.TYPE_INT_ARGB);
    clear.setRGB(2, 1, 0xff336699);
    final BufferedImage read = Pictures.read(Samples.png(clear));
    assertThat(read.getType()).isEqualTo(BufferedImage.TYPE_INT_RGB);
    assertThat(read.getWidth()).isEqualTo(6);
    assertThat(read.getHeight()).isEqualTo(4);
    assertThat(read.getRGB(2, 1)).isEqualTo(0xff336699);
  }

  @Test
  void whatIsNoPictureIsAnError() {
    assertThatThrownBy(() -> Pictures.read(new byte[] {1, 2, 3}))
        .isInstanceOf(IOException.class)
        .hasMessage("art error: not a picture");
  }

  @Test
  void writesAJpegOfTheSameSizeAndNearlyTheSameColours() throws IOException {
    final byte[] jpeg = Pictures.jpeg(Samples.with(Samples.scene(), 50, 40, 30, 20));
    assertThat(jpeg[0]).isEqualTo((byte) 0xff);
    assertThat(jpeg[1]).isEqualTo((byte) 0xd8);
    final BufferedImage read = ImageIO.read(new ByteArrayInputStream(jpeg));
    assertThat(read.getWidth()).isEqualTo(Samples.W);
    assertThat(read.getHeight()).isEqualTo(Samples.H);
    assertThat(read.getRGB(65, 50) & 0xff).isBetween(0xd8, 0xe0);
    assertThat(read.getRGB(150, 120) & 0xff).isBetween(0x10, 0x18);
    // At this quality a flat scene is small, and smaller than the same picture at full quality.
    assertThat(jpeg.length).isBetween(500, 3500);
  }

  @Test
  void writesAtABetterQualityThanJavasOwn() throws IOException {
    final BufferedImage noisy = new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB);
    final Random random = new Random(1);
    for (int y = 0; y < 64; y++) {
      for (int x = 0; x < 64; x++) noisy.setRGB(x, y, random.nextInt(0x1000000));
    }
    final ByteArrayOutputStream usual = new ByteArrayOutputStream();
    ImageIO.write(noisy, "jpg", usual);
    assertThat(Pictures.jpeg(noisy).length).isGreaterThan(usual.size() * 5 / 4);
  }
}
