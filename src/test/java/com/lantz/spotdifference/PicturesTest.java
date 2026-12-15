package com.lantz.spotdifference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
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
}
