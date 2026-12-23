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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * The scenes on offer, and how the painter is asked for them.
 *
 * <p>A scene is a list of things, each named with its colour, so that a change can name one of them
 * ("the tractor is blue instead of green"). The style keeps the colours flat and the outlines bold:
 * a difference is then a clear patch, not a shimmer.
 */
final class Scenes {

  /** Added to every scene's prompt. */
  static final String STYLE =
      " Children's picture-book illustration, flat bright colours, bold clean black outlines,"
          + " every object drawn clearly and apart from the others, no people, no words, no"
          + " letters.";

  /** Put before every change: the painter paints the whole picture again, and should keep it. */
  static final String KEEP =
      "Keep this picture exactly as it is: the same drawing, the same objects in the same places,"
          + " the same colours, the same outlines. Change only one thing: ";

  private static final List<Scene> ALL =
      List.of(
          new Scene(
              "farm",
              "On the farm",
              "🚜",
              "A busy farmyard seen from the front: a red barn with a round window, a green"
                  + " tractor, a scarecrow wearing a straw hat, a brown cow, three white chickens,"
                  + " a yellow sun in the blue sky, two white clouds, an apple tree with red"
                  + " apples, a small blue pond with a duck on it, a wooden fence, an orange cat"
                  + " sitting on a hay bale, a windmill on a hill.",
              List.of(
                  "the tractor is blue instead of green.",
                  "the sun is gone from the sky; plain blue sky is where it was.",
                  "the duck is gone from the pond; plain water is where it was.",
                  "the scarecrow's hat is purple.",
                  "the cat on the hay bale is black instead of orange.",
                  "the round window of the barn is gone; plain red wall is where it was.",
                  "the apples on the tree are yellow instead of red.",
                  "one more small bird is flying in the sky.",
                  "the cow has a pink bow on its head.",
                  "one of the chickens is gone; plain ground is where it was.",
                  "the windmill's sails are blue.",
                  "a pumpkin lies on the grass in front of the fence.")),
          new Scene(
              "beach",
              "At the beach",
              "🏖️",
              "A busy sandy beach: a red and white striped umbrella, a yellow bucket and a green"
                  + " spade, a sandcastle with a little flag, a blue sailing boat on the sea, a"
                  + " white lighthouse on a rock, an orange crab, a purple starfish, a beach"
                  + " ball, a seagull on a wooden post, a yellow sun, a palm tree with coconuts,"
                  + " a pink towel.",
              List.of(
                  "the bucket is red instead of yellow.",
                  "the crab is gone; plain sand is where it was.",
                  "the flag on the sandcastle is gone.",
                  "the sailing boat's hull is green instead of blue.",
                  "the starfish is orange instead of purple.",
                  "the seagull is gone from the post; the post stands empty.",
                  "the towel is blue instead of pink.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the coconuts are gone from the palm tree.",
                  "one more small sailing boat is on the sea near the horizon.",
                  "the umbrella's stripes are blue and white.",
                  "a seashell lies on the sand next to the towel.")),
          new Scene(
              "playground",
              "At the playground",
              "🛝",
              "A busy playground in a park, with nobody in it: a red slide, a swing set with two"
                  + " blue seats, a yellow seesaw, a sandpit with a green bucket, an orange"
                  + " football, a purple kite in the sky, a wooden bench with a red balloon tied"
                  + " to it, a tree with a birdhouse, a blue tricycle, a yellow sun, two white"
                  + " clouds, a brown squirrel on the grass.",
              List.of(
                  "the slide is green instead of red.",
                  "the kite is gone from the sky; plain sky is where it was.",
                  "the balloon is yellow instead of red.",
                  "the football is gone; plain grass is where it was.",
                  "the tricycle is pink instead of blue.",
                  "the birdhouse is gone from the tree.",
                  "the bucket in the sandpit is red instead of green.",
                  "the squirrel is gone; plain grass is where it was.",
                  "the seesaw is purple instead of yellow.",
                  "one of the clouds is gone; plain sky is where it was.",
                  "a small bird sits on the back of the bench.",
                  "the swing seats are orange instead of blue.")),
          new Scene(
              "space",
              "In space",
              "🚀",
              "A busy outer-space scene on a dark blue sky: a red rocket with a round window, a"
                  + " yellow planet with a ring, a green alien in a purple flying saucer, the"
                  + " blue and green Earth, a grey moon with craters and a small flag on it, a"
                  + " satellite with two solar panels, an orange comet with a tail, a moon buggy"
                  + " on the moon, a pink planet with stripes, many small yellow stars.",
              List.of(
                  "the rocket is blue instead of red.",
                  "the ring of the yellow planet is gone.",
                  "the alien is orange instead of green.",
                  "the flag on the moon is gone.",
                  "the comet is gone; plain dark sky is where it was.",
                  "the flying saucer is yellow instead of purple.",
                  "the satellite is gone; plain dark sky is where it was.",
                  "the striped planet is green instead of pink.",
                  "the moon buggy is gone from the moon.",
                  "the rocket's round window is gone.",
                  "one more small red planet is in the sky.",
                  "the Earth is gone; plain dark sky is where it was.")),
          new Scene(
              "sea",
              "Under the sea",
              "🐠",
              "A busy scene under the sea: an orange clownfish, a green turtle, a pink octopus, a"
                  + " small yellow submarine with a round window, a brown treasure chest with gold"
                  + " coins, a red crab, purple coral, a yellow seahorse, a blue jellyfish, an"
                  + " orange starfish on a rock, a grey anchor, green seaweed, bubbles.",
              List.of(
                  "the clownfish is blue instead of orange.",
                  "the turtle is gone; plain water is where it was.",
                  "the octopus is purple instead of pink.",
                  "the submarine is red instead of yellow.",
                  "the crab is gone; plain sand is where it was.",
                  "the seahorse is green instead of yellow.",
                  "the jellyfish is gone; plain water is where it was.",
                  "the starfish is gone from the rock.",
                  "the anchor is gone; plain sand is where it was.",
                  "the coral is orange instead of purple.",
                  "one more small yellow fish swims near the top.",
                  "the gold coins are gone from the treasure chest.")),
          new Scene(
              "toys",
              "In the toy shop",
              "🧸",
              "The shelves of a toy shop seen from the front: a brown teddy bear, a red toy train,"
                  + " a blue robot, a yellow rubber duck, a stack of coloured building blocks, a"
                  + " green dinosaur, a pink doll's house, a striped ball, a red drum, a toy"
                  + " aeroplane hanging from the ceiling, a white rocking horse, a purple spinning"
                  + " top.",
              List.of(
                  "the toy train is green instead of red.",
                  "the rubber duck is gone; the empty shelf is where it was.",
                  "the robot is orange instead of blue.",
                  "the dinosaur is purple instead of green.",
                  "the drum is gone; the empty shelf is where it was.",
                  "the teddy bear wears a red bow tie.",
                  "the doll's house is blue instead of pink.",
                  "the spinning top is gone; the empty shelf is where it was.",
                  "the aeroplane is gone from the ceiling.",
                  "the ball is plain yellow instead of striped.",
                  "the rocking horse is brown instead of white.",
                  "one more building block lies on the floor.")),
          new Scene(
              "garden",
              "In the garden",
              "🌻",
              "A busy garden: three tall sunflowers, a red watering can, a blue wheelbarrow, a"
                  + " garden gnome with a red hat, a white picket fence, a stone bird bath with a"
                  + " small bird on it, an orange butterfly, a snail, a wooden shed with a blue"
                  + " door, a row of carrots, a yellow beehive, a green garden hose, a yellow sun.",
              List.of(
                  "the watering can is green instead of red.",
                  "the gnome's hat is blue instead of red.",
                  "the butterfly is gone; nothing is where it was.",
                  "the wheelbarrow is yellow instead of blue.",
                  "the bird is gone from the bird bath.",
                  "the shed door is red instead of blue.",
                  "the snail is gone; plain grass is where it was.",
                  "one of the sunflowers is gone.",
                  "the beehive is gone; plain grass is where it was.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "a ladybird sits on the fence.",
                  "the gnome is gone; plain grass is where it was.")),
          new Scene(
              "winter",
              "In the snow",
              "⛄",
              "A busy snowy winter scene: a snowman with a carrot nose, a blue scarf and a black"
                  + " hat, a red sledge, a wooden cabin with a green door and smoke from its"
                  + " chimney, three pine trees with snow on them, a brown reindeer, a red"
                  + " postbox, a yellow lantern on a post, a robin on a fence, a pair of green"
                  + " mittens hanging on a line, a pale yellow moon, a frozen pond.",
              List.of(
                  "the snowman's scarf is red instead of blue.",
                  "the snowman's hat is gone.",
                  "the sledge is green instead of red.",
                  "the cabin door is red instead of green.",
                  "the smoke is gone from the chimney.",
                  "the robin is gone from the fence.",
                  "the postbox is blue instead of red.",
                  "the mittens are orange instead of green.",
                  "the moon is gone from the sky; plain sky is where it was.",
                  "the lantern is gone; plain snow is where it was.",
                  "the reindeer has a red nose.",
                  "one more small pine tree stands in the snow.")));

  private Scenes() {}

  /** Every scene, in the order the page offers them. */
  static List<Scene> all() {
    return ALL;
  }

  /** The scene with this id, if there is one. */
  static Optional<Scene> find(final String id) {
    return ALL.stream().filter(scene -> scene.id().equals(id)).findFirst();
  }

  /** What the painter is asked for a scene. */
  static String prompt(final Scene scene) {
    return scene.prompt() + STYLE;
  }

  /** What the painter is asked for one change to a scene it is shown. */
  static String change(final String change) {
    return KEEP + change;
  }

  /**
   * Changes that fit any scene, asked for last when a scene's own gave too few differences: small
   * things added near the picture's corners, where the scenes keep little.
   */
  static final List<String> EXTRAS =
      List.of(
          "add a small red ladybug in the bottom left corner of the picture.",
          "add a small yellow butterfly in the top left corner of the picture.",
          "add a small blue bird flying in the top right corner of the picture.",
          "add a small orange snail in the bottom right corner of the picture.");

  /**
   * A scene's changes in an order of the puzzle's own, so two puzzles of one scene differ in other
   * things.
   *
   * @param scene the scene
   * @param seed the puzzle's seed
   * @return its changes, every one once, then the extras that fit any scene
   */
  static List<String> shuffled(final Scene scene, final long seed) {
    final List<String> changes = new ArrayList<>(scene.changes());
    Collections.shuffle(changes, new Random(seed));
    changes.addAll(EXTRAS);
    return changes;
  }
}
