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

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.io.IOException;
import net.blantz.appcommons.testing.TestNet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArtClientTest {

  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};

  private WireMockServer router;
  private ArtClient art;

  @BeforeEach
  void setUp() {
    router = new WireMockServer(options().bindAddress(TestNet.LOOPBACK).dynamicPort());
    router.start();
    art =
        new ArtClient(
            Samples.props(
                "http://" + TestNet.LOOPBACK + ":" + router.port() + "/v1/images/art", "puzzles"));
  }

  @AfterEach
  void tearDown() {
    router.stop();
  }

  @Test
  void asksForASceneAndAnswersThePng() throws Exception {
    router.stubFor(post("/v1/images/art").willReturn(aResponse().withStatus(200).withBody(PNG)));

    assertThat(art.scene("a farmyard", 7)).isEqualTo(PNG);

    router.verify(
        postRequestedFor(urlEqualTo("/v1/images/art"))
            .withHeader("Content-Type", equalTo("application/json"))
            .withRequestBody(
                equalToJson(
                    "{\"kind\":\"slide\",\"prompt\":\"a farmyard\","
                        + "\"width\":320,\"height\":240,\"seed\":7}"))
            .withoutHeader("Upgrade"));
  }

  @Test
  void asksForAChangeToAPictureItSends() throws Exception {
    router.stubFor(post("/v1/images/art").willReturn(aResponse().withStatus(200).withBody(PNG)));

    assertThat(art.changed("the tractor is blue", new byte[] {'A', 'B', 'C'}, 8)).isEqualTo(PNG);

    router.verify(
        postRequestedFor(urlEqualTo("/v1/images/art"))
            .withRequestBody(
                equalToJson(
                    "{\"kind\":\"poster\",\"prompt\":\"the tractor is blue\","
                        + "\"width\":320,\"height\":240,\"seed\":8,\"image\":\"QUJD\"}")));
  }

  @Test
  void aRefusalIsAnError() {
    router.stubFor(post("/v1/images/art").willReturn(aResponse().withStatus(503)));
    assertThatThrownBy(() -> art.scene("p", 1))
        .isInstanceOf(IOException.class)
        .hasMessage("art error: HTTP 503 from the router");
  }

  @Test
  void noPictureIsAnError() {
    router.stubFor(post("/v1/images/art").willReturn(aResponse().withStatus(200)));
    assertThatThrownBy(() -> art.changed("p", new byte[] {1}, 1))
        .isInstanceOf(IOException.class)
        .hasMessage("art error: no picture");
  }

  @Test
  void aRouterSlowerThanTheTimeoutIsAnError() {
    router.stubFor(
        post("/v1/images/art")
            .willReturn(aResponse().withStatus(200).withBody(PNG).withFixedDelay(7000)));
    assertThatThrownBy(() -> art.scene("p", 1)).isInstanceOf(IOException.class);
  }
}
