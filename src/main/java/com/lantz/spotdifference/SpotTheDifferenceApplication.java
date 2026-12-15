package com.lantz.spotdifference;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Spot the Difference: two pictures of one scene, and a few things that differ between them. */
@SpringBootApplication
@EnableConfigurationProperties(SpotTheDifferenceProperties.class)
@EnableScheduling
// Not a utility class: Spring instantiates (and CGLIB-proxies) it as a @Configuration, so it needs
// a non-private constructor. Same targeted suppression as the other apps in this workspace.
@SuppressWarnings("PMD.UseUtilityClass")
public class SpotTheDifferenceApplication {

  public static void main(final String[] args) {
    SpringApplication.run(SpotTheDifferenceApplication.class, args);
  }
}
