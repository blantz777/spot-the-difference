package com.lantz.spotdifference;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

/** Reads the painter's pictures and writes a puzzle's. */
final class Pictures {

  /** Good enough that the flat colours of a scene show no blocks. */
  static final float QUALITY = 0.92f;

  private Pictures() {}

  /**
   * A picture file as plain RGB pixels.
   *
   * @param file a PNG or JPEG file's bytes
   * @return the picture
   * @throws IOException if the bytes are no picture Java reads
   */
  static BufferedImage read(final byte[] file) throws IOException {
    final BufferedImage read = ImageIO.read(new ByteArrayInputStream(file));
    if (read == null) throw new IOException("art error: not a picture");
    final BufferedImage rgb =
        new BufferedImage(read.getWidth(), read.getHeight(), BufferedImage.TYPE_INT_RGB);
    final Graphics2D g = rgb.createGraphics();
    g.drawImage(read, 0, 0, null);
    g.dispose();
    return rgb;
  }

  /**
   * A picture as a JPEG file.
   *
   * @param picture the picture
   * @return the file's bytes
   * @throws IOException if it can't be written
   */
  static byte[] jpeg(final BufferedImage picture) throws IOException {
    final ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
    final ImageWriteParam param = writer.getDefaultWriteParam();
    param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
    param.setCompressionQuality(QUALITY);
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (ImageOutputStream stream = ImageIO.createImageOutputStream(out)) {
      writer.setOutput(stream);
      writer.write(null, new IIOImage(picture, null, null), param);
    } finally {
      writer.dispose();
    }
    return out.toByteArray();
  }
}
