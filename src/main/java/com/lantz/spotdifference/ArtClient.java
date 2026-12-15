package com.lantz.spotdifference;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import org.springframework.stereotype.Service;

/** Has the router paint a puzzle's pictures ({@code POST /v1/images/art}). */
@Service
public class ArtClient {

  private final SpotTheDifferenceProperties props;
  private final ObjectMapper mapper = new ObjectMapper();
  private final HttpClient http;

  public ArtClient(final SpotTheDifferenceProperties props) {
    this.props = props;
    this.http =
        HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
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
    return paint(body("slide", prompt, seed));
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
    return paint(
        body("poster", prompt, seed).put("image", Base64.getEncoder().encodeToString(picture)));
  }

  private ObjectNode body(final String kind, final String prompt, final int seed) {
    return mapper
        .createObjectNode()
        .put("kind", kind)
        .put("prompt", prompt)
        .put("width", props.width())
        .put("height", props.height())
        .put("seed", seed);
  }

  private byte[] paint(final ObjectNode body) throws IOException, InterruptedException {
    final HttpResponse<byte[]> res =
        http.send(
            HttpRequest.newBuilder(URI.create(props.artUrl()))
                .timeout(Duration.ofSeconds(props.artTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build(),
            HttpResponse.BodyHandlers.ofByteArray());
    if (res.statusCode() != 200) {
      throw new IOException("art error: HTTP " + res.statusCode() + " from the router");
    }
    if (res.body().length == 0) throw new IOException("art error: no picture");
    return res.body();
  }
}
