package com.lantz.spotdifference;

import java.util.List;

/**
 * A scene a puzzle can show.
 *
 * @param id its id
 * @param label what the page calls it
 * @param emoji a picture for its button
 * @param prompt what the painter is asked to paint: many things, each one clear and by itself
 * @param changes one small change each that the painter can be asked for
 */
public record Scene(String id, String label, String emoji, String prompt, List<String> changes) {}
