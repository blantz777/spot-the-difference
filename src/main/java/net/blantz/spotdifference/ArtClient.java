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

import java.io.IOException;
import java.time.Duration;
import net.blantz.appcommons.ArtPainter;
import net.blantz.appcommons.ArtPainter.Picture;
import org.springframework.stereotype.Service;

/** Has the router paint a puzzle's pictures ({@code POST /v1/images/art}). */
@Service
public class ArtClient {

  private final SpotTheDifferenceProperties props;
  private final ArtPainter painter;

  public ArtClient(final SpotTheDifferenceProperties props) {
    this.props = props;
    this.painter = new ArtPainter(props.artUrl(), Duration.ofSeconds(props.artTimeoutSeconds()));
  }

  /**
   * Paints a scene.
   *
   * @param prompt what to paint
   * @param seed the painter's seed
   * @return the PNG file's bytes
   * @throws IOException if the router refused, failed, took too long or answered no picture
   * @throws InterruptedException if interrupted while waiting
   */
  public byte[] scene(final String prompt, final int seed)
      throws IOException, InterruptedException {
    return painter.paint(picture("slide", prompt, seed));
  }

  /**
   * Paints a picture again as the prompt says: the same scene with something changed.
   *
   * @param prompt what to change
   * @param picture the picture's file bytes
   * @param seed the painter's seed
   * @return the PNG file's bytes
   * @throws IOException if the router refused, failed, took too long or answered no picture
   * @throws InterruptedException if interrupted while waiting
   */
  public byte[] changed(final String prompt, final byte[] picture, final int seed)
      throws IOException, InterruptedException {
    return painter.paint(picture("poster", prompt, seed).from(picture));
  }

  private Picture picture(final String kind, final String prompt, final int seed) {
    return Picture.of(kind, prompt, props.width(), props.height()).seed(seed);
  }
}
