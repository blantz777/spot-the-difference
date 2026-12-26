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
                  "the cat on the hay bale is white instead of orange.",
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
                  "one more small pine tree stands in the snow.")),
          new Scene(
              "jungle",
              "In the jungle",
              "🦜",
              "A busy jungle scene: a red parrot on a branch, a green snake wound round a"
                  + " tree, a brown monkey hanging from a vine, an orange tiger, a yellow toucan"
                  + " with a big orange beak, a blue butterfly, a pink flower, a grey elephant, a"
                  + " waterfall falling into a blue pool, a green frog on a rock, a bunch of"
                  + " yellow bananas on a tree, a wooden rope bridge.",
              List.of(
                  "the parrot is blue instead of red.",
                  "the snake is purple instead of green.",
                  "the monkey is gone from the vine.",
                  "the butterfly is orange instead of blue.",
                  "the flower is yellow instead of pink.",
                  "the frog is gone from the rock.",
                  "the bananas are gone from the tree.",
                  "the toucan's beak is red instead of orange.",
                  "the elephant is pink instead of grey.",
                  "the tiger wears a blue bow tie.",
                  "the rope bridge is gone.",
                  "one more small red flower grows beside the pool.")),
          new Scene(
              "kitchen",
              "In the kitchen",
              "🍳",
              "A busy kitchen seen from the front, with nobody in it: a red kettle on a"
                  + " white cooker, a blue fridge, a yellow teapot, a green mixing bowl with a"
                  + " wooden spoon in it, a brown loaf of bread, a bowl of red apples, a purple"
                  + " jug, an orange oven glove hanging on a hook, a striped tea towel, a pink"
                  + " cake on a stand, a window with a potted plant, a black frying pan hanging on"
                  + " the wall.",
              List.of(
                  "the kettle is green instead of red.",
                  "the teapot is blue instead of yellow.",
                  "the loaf of bread is gone; the empty worktop is where it was.",
                  "the apples in the bowl are green instead of red.",
                  "the jug is gone; the empty worktop is where it was.",
                  "the oven glove is blue instead of orange.",
                  "the cake is gone from the stand.",
                  "the potted plant is gone from the window.",
                  "the frying pan is gone from the wall.",
                  "the fridge is pink instead of blue.",
                  "the wooden spoon is gone from the mixing bowl.",
                  "a yellow banana lies beside the bowl of apples.")),
          new Scene(
              "castle",
              "At the castle",
              "🏰",
              "A fairy-tale castle on a green hill, with nobody there: grey stone towers"
                  + " with red pointed roofs, a blue flag on the tallest tower, a wooden"
                  + " drawbridge over a blue moat, a green dragon sitting on the grass, a white"
                  + " horse, a golden crown on a purple cushion, a brown treasure chest, a silver"
                  + " shield with a red cross leaning on the wall, a yellow sun, two white clouds,"
                  + " a rainbow, an orange tent.",
              List.of(
                  "the flag on the tallest tower is yellow instead of blue.",
                  "the dragon is purple instead of green.",
                  "the horse is brown instead of white.",
                  "the crown is gone from the cushion.",
                  "the shield is gone; plain wall is where it was.",
                  "the rainbow is gone from the sky.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "one of the clouds is gone; plain sky is where it was.",
                  "the tent is blue instead of orange.",
                  "the treasure chest is gone; plain grass is where it was.",
                  "a small white swan swims on the moat.",
                  "a red apple lies on the grass in front of the horse.")),
          new Scene(
              "pond",
              "At the pond",
              "🐸",
              "A busy pond in summer: a green frog on a lily pad, a white swan, a yellow"
                  + " duck with three ducklings, a blue dragonfly, a pink water lily, a brown"
                  + " beaver beside a pile of sticks, a red rowing boat tied to a wooden jetty,"
                  + " tall brown bulrushes, an orange fish jumping out of the water, a grey heron"
                  + " standing in the water, a turtle on a log, a yellow sun.",
              List.of(
                  "the frog is gone from the lily pad.",
                  "the swan is pink instead of white.",
                  "the dragonfly is red instead of blue.",
                  "the water lily is yellow instead of pink.",
                  "the rowing boat is green instead of red.",
                  "the jumping fish is gone; plain water is where it was.",
                  "the heron is gone; plain water is where it was.",
                  "the turtle is gone from the log.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "one of the ducklings is gone; plain water is where it was.",
                  "the beaver is gone; only the pile of sticks is there.",
                  "one more pink water lily floats near the boat.")),
          new Scene(
              "bedroom",
              "In the bedroom",
              "🛏️",
              "A child's tidy bedroom seen from the front, with nobody in it: a bed with a"
                  + " blue blanket and a yellow pillow, a brown teddy bear on the bed, a red lamp"
                  + " on a bedside table, a green rug, a window with purple curtains and a"
                  + " crescent moon outside, a bookshelf with coloured books, an orange toy car on"
                  + " the floor, a pair of red slippers, a white toy rabbit on a chair, a mobile"
                  + " of yellow stars hanging from the ceiling, a striped sock on the floor.",
              List.of(
                  "the blanket is green instead of blue.",
                  "the pillow is pink instead of yellow.",
                  "the teddy bear is gone from the bed.",
                  "the lamp is blue instead of red.",
                  "the rug is orange instead of green.",
                  "the curtains are red instead of purple.",
                  "the moon is gone from the window.",
                  "the toy car is gone; plain floor is where it was.",
                  "the slippers are blue instead of red.",
                  "the toy rabbit is gone from the chair.",
                  "the sock is gone; plain floor is where it was.",
                  "a red ball lies on the rug.")),
          new Scene(
              "dinosaurs",
              "With the dinosaurs",
              "🦕",
              "A busy prehistoric valley: a green long-necked dinosaur eating leaves from a"
                  + " tall tree, an orange tyrannosaurus, a blue triceratops with three horns, a"
                  + " purple pterodactyl flying in the sky, a red volcano with grey smoke, a"
                  + " yellow baby dinosaur hatching from a white egg, a nest with two eggs, large"
                  + " green ferns, a palm tree, a blue river, a grey boulder, a yellow sun.",
              List.of(
                  "the long-necked dinosaur is pink instead of green.",
                  "the tyrannosaurus is red instead of orange.",
                  "the triceratops is green instead of blue.",
                  "the pterodactyl is gone from the sky; plain sky is where it was.",
                  "the smoke is gone from the volcano.",
                  "the baby dinosaur is blue instead of yellow.",
                  "one of the eggs is gone from the nest.",
                  "the boulder is gone; plain ground is where it was.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the volcano is purple instead of red.",
                  "a small red dragonfly flies above the river.",
                  "one more white egg lies on the ground beside the river.")),
          new Scene(
              "harbour",
              "At the harbour",
              "⚓",
              "A busy little harbour with nobody in it: a red fishing boat, a yellow"
                  + " sailing boat with a white sail, a blue tugboat with a smoking funnel, a red"
                  + " and white striped lighthouse, a wooden pier, a grey seagull on a post, an"
                  + " orange lifebuoy hanging on the pier, a stack of brown crates, a green"
                  + " fishing net, a black anchor on the quay, a row of three coloured houses, a"
                  + " yellow sun.",
              List.of(
                  "the fishing boat is green instead of red.",
                  "the sailing boat's hull is purple instead of yellow.",
                  "the smoke is gone from the tugboat's funnel.",
                  "the seagull is gone from the post; the post stands empty.",
                  "the lifebuoy is gone from the pier.",
                  "the anchor is gone; plain quay is where it was.",
                  "the fishing net is blue instead of green.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the tugboat is orange instead of blue.",
                  "the crates are gone; plain quay is where they were.",
                  "the lighthouse's stripes are blue and white.",
                  "a small orange fish jumps out of the water.")),
          new Scene(
              "picnic",
              "At the picnic",
              "🧺",
              "A picnic on the grass in a park, with nobody there: a red and white checked"
                  + " blanket, a brown wicker basket, a slice of watermelon, a yellow cheese, a"
                  + " loaf of bread, a bunch of purple grapes, a blue flask, two orange cups, a"
                  + " green apple, a pink cupcake with a cherry on top, a line of black ants, a"
                  + " blue bird in a tree, a red kite caught in the tree, a yellow sun.",
              List.of(
                  "the blanket's squares are blue and white.",
                  "the flask is red instead of blue.",
                  "the grapes are green instead of purple.",
                  "the apple is red instead of green.",
                  "the cheese is gone; plain blanket is where it was.",
                  "the cherry is gone from the cupcake.",
                  "the ants are gone; plain grass is where they were.",
                  "the bird is gone from the tree.",
                  "the kite is yellow instead of red.",
                  "one of the cups is gone; plain blanket is where it was.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "a brown squirrel sits on the grass beside the basket.")),
          new Scene(
              "ice",
              "On the ice",
              "🐧",
              "A busy icy polar scene: three black and white penguins, a white polar bear,"
                  + " a grey seal on an ice floe, a blue igloo, a red sledge, an orange tent, a"
                  + " blue whale's tail above the water, a green fishing rod beside a round hole"
                  + " in the ice, a yellow fish lying on the ice, a red flag on a pole, large"
                  + " white icebergs, a pale yellow sun.",
              List.of(
                  "one of the penguins is gone; plain ice is where it was.",
                  "the seal is gone from the ice floe.",
                  "the sledge is blue instead of red.",
                  "the tent is green instead of orange.",
                  "the whale's tail is gone; plain water is where it was.",
                  "the fish is gone; plain ice is where it was.",
                  "the flag is yellow instead of red.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "one of the penguins wears a red woolly hat.",
                  "the polar bear wears a green scarf.",
                  "the fishing rod is gone.",
                  "the igloo is pink instead of blue.")),
          new Scene(
              "circus",
              "At the circus",
              "🎪",
              "A circus ring with nobody in it: a red and yellow striped big top tent, a"
                  + " grey elephant standing on a blue ball, a brown seal balancing a red ball on"
                  + " its nose, a yellow lion sitting on a green stool, a white horse with a pink"
                  + " feather on its head, a purple cannon, a unicycle, three juggling clubs, a"
                  + " string of coloured bunting, a blue drum, a hoop on a stand, a bunch of"
                  + " balloons.",
              List.of(
                  "the elephant's ball is green instead of blue.",
                  "the ball is gone from the seal's nose.",
                  "the lion's stool is red instead of green.",
                  "the horse's feather is blue instead of pink.",
                  "the cannon is orange instead of purple.",
                  "the unicycle is gone; plain ground is where it was.",
                  "the drum is red instead of blue.",
                  "the hoop is gone from its stand.",
                  "the balloons are gone.",
                  "one of the juggling clubs is gone.",
                  "the elephant wears a small yellow hat.",
                  "a small white rabbit sits beside the cannon.")),
          new Scene(
              "desert",
              "In the desert",
              "🌵",
              "A busy desert scene: a tall green cactus with a pink flower, a brown camel"
                  + " with a red saddle, yellow sand dunes, an orange lizard on a rock, a grey"
                  + " vulture on a dead tree, a blue oasis pool with two palm trees, a white tent"
                  + " with a red flag, a green snake, a brown scorpion, a round yellow sun, a"
                  + " pyramid in the distance, a purple beetle.",
              List.of(
                  "the cactus flower is yellow instead of pink.",
                  "the camel's saddle is blue instead of red.",
                  "the lizard is green instead of orange.",
                  "the vulture is gone from the dead tree.",
                  "the flag is gone from the tent.",
                  "the snake is red instead of green.",
                  "the scorpion is gone; plain sand is where it was.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the pyramid is gone; plain sand and sky are where it was.",
                  "the beetle is gone; plain sand is where it was.",
                  "the tent is blue instead of white.",
                  "one more small cactus stands in the sand.")),
          new Scene(
              "bakery",
              "In the bakery",
              "🧁",
              "The counter and shelves of a bakery seen from the front, with nobody there:"
                  + " a pink cake with three candles, a tray of brown pretzels, a row of yellow"
                  + " cupcakes with red cherries, a long loaf of bread, a chocolate doughnut with"
                  + " sprinkles, a glass jar of coloured sweets, a blue set of scales, a wooden"
                  + " rolling pin, a white chef's hat on a hook, a striped paper bag, a purple"
                  + " teapot, a yellow hanging lamp.",
              List.of(
                  "the cake is blue instead of pink.",
                  "one of the candles is gone from the cake.",
                  "the cherries on the cupcakes are blue instead of red.",
                  "the doughnut is gone; the empty counter is where it was.",
                  "the scales are red instead of blue.",
                  "the rolling pin is gone; the empty counter is where it was.",
                  "the chef's hat is gone from the hook.",
                  "the teapot is orange instead of purple.",
                  "the paper bag is gone; the empty counter is where it was.",
                  "the long loaf of bread is gone; the empty shelf is where it was.",
                  "the hanging lamp is green instead of yellow.",
                  "a small grey mouse peeks out from behind the jar of sweets.")),
          new Scene(
              "woods",
              "In the woods",
              "🦊",
              "A busy woodland clearing: an orange fox, a brown owl in a hole in a tree, a"
                  + " red squirrel holding an acorn, a grey rabbit, a hedgehog, three red"
                  + " mushrooms with white spots, a blue bird on a branch, a brown deer with"
                  + " antlers, a fallen log, a small stream with a wooden bridge, purple flowers,"
                  + " a yellow butterfly, a bird's nest with blue eggs.",
              List.of(
                  "the fox is grey instead of orange.",
                  "the owl is gone from the hole in the tree.",
                  "the acorn is gone from the squirrel's paws.",
                  "the rabbit is white instead of grey.",
                  "the hedgehog is gone; plain grass is where it was.",
                  "the mushrooms are yellow with white spots.",
                  "the bird on the branch is red instead of blue.",
                  "the flowers are yellow instead of purple.",
                  "the butterfly is gone; nothing is where it was.",
                  "the eggs are gone from the nest.",
                  "the deer's antlers are gone.",
                  "a green frog sits on the fallen log.")),
          new Scene(
              "airport",
              "At the airport",
              "✈️",
              "A busy airport with nobody in it: a white aeroplane with a red tail, a"
                  + " yellow helicopter, a blue control tower, a green luggage truck pulling two"
                  + " carts of suitcases, an orange windsock on a pole, a red fire engine, a small"
                  + " purple propeller plane in the sky, a hot-air balloon with rainbow stripes,"
                  + " a grey hangar, a silver fuel tanker, two white clouds, a yellow sun.",
              List.of(
                  "the aeroplane's tail is blue instead of red.",
                  "the helicopter is green instead of yellow.",
                  "the windsock is gone from its pole.",
                  "the fire engine is yellow instead of red.",
                  "the propeller plane is gone from the sky; plain sky is where it was.",
                  "the hot-air balloon is gone; plain sky is where it was.",
                  "one of the clouds is gone; plain sky is where it was.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the luggage truck is red instead of green.",
                  "the control tower is orange instead of blue.",
                  "the fuel tanker is gone; plain ground is where it was.",
                  "one more small white cloud is in the sky.")),
          new Scene(
              "island",
              "On the pirate island",
              "🏝️",
              "A small pirate island with nobody on it: a wooden pirate ship with white"
                  + " sails and a black flag, a palm tree with coconuts, an open treasure chest"
                  + " full of gold, a red parrot on a barrel, a brown spade stuck in the sand, a"
                  + " rolled-up map, a green bottle on the beach, a grey shark fin in the water,"
                  + " an orange crab, a brass telescope, a blue rowing boat, a yellow sun.",
              List.of(
                  "the ship's flag is red instead of black.",
                  "the parrot is green instead of red.",
                  "the coconuts are gone from the palm tree.",
                  "the gold is gone from the treasure chest.",
                  "the spade is gone; plain sand is where it was.",
                  "the bottle is blue instead of green.",
                  "the shark fin is gone; plain water is where it was.",
                  "the crab is gone; plain sand is where it was.",
                  "the telescope is gone; plain sand is where it was.",
                  "the rowing boat is red instead of blue.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "a pink seashell lies on the sand beside the barrel.")),
          new Scene(
              "music",
              "In the music room",
              "🎸",
              "A music room seen from the front, with nobody in it: a black piano, a red"
                  + " guitar on a stand, a blue drum kit, a yellow trumpet, a brown violin with"
                  + " its bow, a green xylophone, a purple tambourine, a pair of orange maracas, a"
                  + " silver flute, a golden harp, a pink triangle hanging on a hook, a wooden"
                  + " stool.",
              List.of(
                  "the guitar is blue instead of red.",
                  "the drum kit is red instead of blue.",
                  "the trumpet is gone; plain floor is where it was.",
                  "the violin's bow is gone.",
                  "the xylophone is orange instead of green.",
                  "the tambourine is gone; plain floor is where it was.",
                  "the maracas are green instead of orange.",
                  "the flute is gone.",
                  "the triangle is gone from the hook.",
                  "the harp is pink instead of golden.",
                  "the piano is white instead of black.",
                  "a small grey cat sits on the stool.")),
          new Scene(
              "savannah",
              "On the savannah",
              "🦁",
              "A busy African savannah: a yellow giraffe with brown patches, a grey"
                  + " elephant, a lion with a brown mane, a black and white zebra, a pink flamingo"
                  + " standing in a blue waterhole, a grey rhinoceros, a brown meerkat standing"
                  + " on a mound, a green crocodile, a flat-topped acacia tree, a red bird on the"
                  + " elephant's back, an orange sun low in the sky, a brown ostrich.",
              List.of(
                  "the flamingo is gone; plain water is where it was.",
                  "the red bird is gone from the elephant's back.",
                  "the meerkat is gone from the mound.",
                  "the crocodile is purple instead of green.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the elephant is pink instead of grey.",
                  "the zebra is gone; plain grass is where it was.",
                  "the lion's mane is red instead of brown.",
                  "the ostrich is gone; plain grass is where it was.",
                  "the rhinoceros is blue instead of grey.",
                  "the giraffe wears a red scarf.",
                  "a small yellow bird sits in the acacia tree.")),
          new Scene(
              "station",
              "At the train station",
              "🚂",
              "A little railway station with nobody in it: a red steam engine with a black"
                  + " funnel and white smoke, a blue carriage, a green goods wagon full of logs, a"
                  + " yellow station house with a red roof, a signal with a red light, a brown"
                  + " suitcase and a green suitcase on the platform, a wooden bench, a lamp post,"
                  + " a level crossing gate with red and white stripes, a tunnel in a green hill,"
                  + " a black and white cow in a field, a yellow sun.",
              List.of(
                  "the steam engine is green instead of red.",
                  "the smoke is gone from the engine's funnel.",
                  "the carriage is yellow instead of blue.",
                  "the logs are gone from the goods wagon.",
                  "the signal's light is green instead of red.",
                  "the brown suitcase is gone; plain platform is where it was.",
                  "the bench is gone; plain platform is where it was.",
                  "the cow is gone; plain field is where it was.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the station house's roof is blue instead of red.",
                  "the green suitcase is purple.",
                  "a grey pigeon stands on the platform.")),
          new Scene(
              "campsite",
              "At the campsite",
              "⛺",
              "A campsite in a forest clearing at dusk, with nobody there: an orange tent,"
                  + " a campfire with a black pot hanging over it, a red rucksack, a green"
                  + " sleeping bag, a yellow lantern, a blue canoe beside a lake, a fishing rod, a"
                  + " pair of brown boots, a white marshmallow on a stick, a brown owl in a pine"
                  + " tree, a raccoon, a crescent moon and stars.",
              List.of(
                  "the tent is blue instead of orange.",
                  "the pot is gone from over the campfire.",
                  "the rucksack is yellow instead of red.",
                  "the sleeping bag is purple instead of green.",
                  "the lantern is gone; plain grass is where it was.",
                  "the canoe is red instead of blue.",
                  "the fishing rod is gone.",
                  "the boots are red instead of brown.",
                  "the marshmallow is gone from the stick.",
                  "the owl is gone from the pine tree.",
                  "the moon is gone from the sky; plain sky is where it was.",
                  "a small green frog sits beside the lake.")),
          new Scene(
              "birthday",
              "At the birthday party",
              "🎂",
              "A birthday party table seen from the front, with nobody there: a big pink"
                  + " cake with five candles, a pile of presents wrapped in red, blue and green"
                  + " paper, a bunch of balloons, three yellow party hats, a jug of orange juice,"
                  + " a plate of biscuits, a bowl of red jelly, a purple party blower, a string of"
                  + " coloured bunting, a brown teddy bear wearing a party hat, a blue gift bag,"
                  + " striped drinking straws in a glass.",
              List.of(
                  "the cake is blue instead of pink.",
                  "one of the candles is gone from the cake.",
                  "the red present is yellow instead of red.",
                  "one of the balloons is gone.",
                  "one of the yellow party hats is gone; plain table is where it was.",
                  "the juice in the jug is pink instead of orange.",
                  "the jelly is green instead of red.",
                  "the party blower is gone; plain table is where it was.",
                  "the teddy bear's party hat is gone.",
                  "the gift bag is red instead of blue.",
                  "the biscuits are gone; the plate is empty.",
                  "the drinking straws are gone from the glass.")),
          new Scene(
              "building",
              "On the building site",
              "🏗️",
              "A busy building site with nobody on it: a yellow digger, a red crane lifting"
                  + " a grey beam, an orange cement mixer, a blue dumper truck full of sand, a"
                  + " green wheelbarrow, a stack of red bricks, a half-built brick wall, three"
                  + " orange traffic cones, a yellow hard hat on a post, a ladder, a pile of"
                  + " wooden planks, a black bird on the crane, a yellow sun.",
              List.of(
                  "the digger is green instead of yellow.",
                  "the beam is gone from the crane's hook.",
                  "the cement mixer is blue instead of orange.",
                  "the sand is gone from the dumper truck.",
                  "the wheelbarrow is red instead of green.",
                  "one of the traffic cones is gone; plain ground is where it was.",
                  "the hard hat is red instead of yellow.",
                  "the ladder is gone.",
                  "the bird is gone from the crane.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the planks are gone; plain ground is where they were.",
                  "a grey cat sits on the stack of bricks.")),
          new Scene(
              "autumn",
              "In the autumn park",
              "🍂",
              "A park in autumn with nobody in it: trees with red, orange and yellow"
                  + " leaves, a pile of leaves with a rake, a red squirrel holding an acorn, a"
                  + " green park bench, a blue umbrella leaning on the bench, a pair of yellow"
                  + " wellington boots, a puddle, an orange pumpkin, a brown hedgehog, a purple"
                  + " scarf hanging on a branch, a black crow on a lamp post, three brown"
                  + " mushrooms.",
              List.of(
                  "the rake is gone from the pile of leaves.",
                  "the acorn is gone from the squirrel's paws.",
                  "the bench is red instead of green.",
                  "the umbrella is yellow instead of blue.",
                  "the wellington boots are red instead of yellow.",
                  "the pumpkin is gone; plain grass is where it was.",
                  "the hedgehog is gone; plain grass is where it was.",
                  "the scarf is green instead of purple.",
                  "the crow is gone from the lamp post.",
                  "one of the mushrooms is gone; plain grass is where it was.",
                  "the squirrel is grey instead of red.",
                  "a small yellow duck swims in the puddle.")),
          new Scene(
              "bath",
              "At bath time",
              "🛁",
              "A bathroom seen from the front, with nobody in it: a white bathtub full of"
                  + " bubbles, a yellow rubber duck, a red toy boat, a blue towel on a rail, a"
                  + " green bottle of shampoo, a pink sponge, an orange toothbrush in a purple"
                  + " cup, a round mirror, a striped bath mat, a blue toy whale, a bar of yellow"
                  + " soap, a potted plant on the window sill.",
              List.of(
                  "the rubber duck is green instead of yellow.",
                  "the toy boat is blue instead of red.",
                  "the towel is red instead of blue.",
                  "the bottle of shampoo is gone.",
                  "the sponge is yellow instead of pink.",
                  "the toothbrush is gone from the cup.",
                  "the toy whale is gone.",
                  "the soap is gone.",
                  "the potted plant is gone from the window sill.",
                  "the mirror is gone; plain wall is where it was.",
                  "the bath mat is plain red instead of striped.",
                  "one more small rubber duck floats in the bath.")),
          new Scene(
              "fruit",
              "At the fruit stall",
              "🍎",
              "A market fruit and vegetable stall seen from the front, with nobody there: a"
                  + " green and white striped awning, crates of red apples, oranges, yellow"
                  + " bananas, purple grapes and green pears, a big watermelon, a pile of orange"
                  + " carrots, red tomatoes, a pineapple, a bunch of flowers in a blue bucket, a"
                  + " brass set of scales, a brown paper bag, a basket of strawberries.",
              List.of(
                  "the awning's stripes are red and white.",
                  "the apples are green instead of red.",
                  "the bananas are gone; their crate is empty.",
                  "the grapes are green instead of purple.",
                  "the watermelon is gone.",
                  "the pineapple is gone.",
                  "the bucket of flowers is red instead of blue.",
                  "the scales are gone.",
                  "the paper bag is gone.",
                  "the tomatoes are yellow instead of red.",
                  "the carrots are purple instead of orange.",
                  "a brown sparrow sits on the edge of a crate.")),
          new Scene(
              "mountain",
              "In the mountains",
              "🏔️",
              "A busy mountain scene: snowy grey peaks, a red cable car on a wire, a wooden"
                  + " chalet with a red roof and smoke from its chimney, a white goat with horns"
                  + " on a rock, a brown eagle in the sky, a blue lake, green pine trees, a yellow"
                  + " tent, a brown cow with a bell, a waterfall, a red flag on the highest peak,"
                  + " purple flowers in a meadow, a yellow sun.",
              List.of(
                  "the cable car is blue instead of red.",
                  "the smoke is gone from the chimney.",
                  "the goat is gone from the rock.",
                  "the eagle is gone from the sky; plain sky is where it was.",
                  "the tent is orange instead of yellow.",
                  "the cow's bell is gone.",
                  "the flag is gone from the highest peak.",
                  "the flowers in the meadow are yellow instead of purple.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the chalet's roof is green instead of red.",
                  "the cow is white instead of brown.",
                  "a small red boat floats on the lake.")),
          new Scene(
              "pets",
              "In the pet shop",
              "🐹",
              "A pet shop seen from the front, with nobody in it: a goldfish in a round"
                  + " bowl, a green parrot on a perch, a white rabbit in a hutch, a brown hamster"
                  + " on an orange wheel, a grey kitten in a basket, a brown puppy with a red"
                  + " collar, a green tortoise, a blue budgerigar in a cage, a red dog bowl, a"
                  + " yellow ball, a blue lead hanging on a hook, a white bone.",
              List.of(
                  "the goldfish is gone from the bowl.",
                  "the parrot is red instead of green.",
                  "the rabbit is brown instead of white.",
                  "the hamster's wheel is blue instead of orange.",
                  "the kitten is orange instead of grey.",
                  "the puppy's collar is blue instead of red.",
                  "the tortoise is gone; plain floor is where it was.",
                  "the budgerigar is yellow instead of blue.",
                  "the dog bowl is green instead of red.",
                  "the ball is gone; plain floor is where it was.",
                  "the bone is gone; plain floor is where it was.",
                  "the lead is gone from the hook.")),
          new Scene(
              "race",
              "At the race track",
              "🏎️",
              "A race track with nobody there: a red racing car, a blue racing car and a"
                  + " yellow racing car on the track, a black and white chequered flag on a pole,"
                  + " a stack of black tyres, a green tool box, a golden trophy on a stand, three"
                  + " orange cones, a set of traffic lights showing red, an empty grandstand with"
                  + " coloured flags, a white cloud, a yellow sun.",
              List.of(
                  "the red racing car is green instead of red.",
                  "the blue racing car is purple instead of blue.",
                  "the yellow racing car is gone; plain track is where it was.",
                  "the chequered flag is gone from its pole.",
                  "the tyres are gone; plain ground is where they were.",
                  "the tool box is red instead of green.",
                  "the trophy is gone from its stand.",
                  "one of the cones is gone; plain ground is where it was.",
                  "the traffic lights show green instead of red.",
                  "the sun is gone from the sky; plain sky is where it was.",
                  "the cloud is gone; plain sky is where it was.",
                  "a spanner lies on the ground beside the tool box.")),
          new Scene(
              "funfair",
              "At the funfair",
              "🎡",
              "A funfair in the evening with nobody in it: a big wheel with coloured"
                  + " cabins, a carousel with a white horse and a pink horse, a red and white"
                  + " striped tent, a yellow roller coaster car on a blue track, a helter-skelter"
                  + " slide, a stall with pink candyfloss, a bunch of balloons, a green bumper"
                  + " car, a purple teacup ride, a string of coloured lights, a toffee apple, a"
                  + " crescent moon and stars.",
              List.of(
                  "the carousel's pink horse is blue instead of pink.",
                  "the roller coaster car is red instead of yellow.",
                  "the tent's stripes are blue and white.",
                  "the candyfloss is blue instead of pink.",
                  "the balloons are gone.",
                  "the bumper car is orange instead of green.",
                  "the teacup is yellow instead of purple.",
                  "the toffee apple is gone.",
                  "the moon is gone from the sky; plain sky is where it was.",
                  "the white horse is gone from the carousel.",
                  "one of the big wheel's cabins is gone.",
                  "a small brown owl flies in the sky.")),
          new Scene(
              "art",
              "In the art room",
              "🎨",
              "An art room seen from the front, with nobody in it: a wooden easel with a"
                  + " painting of a red flower, a palette with blobs of paint, a jar of brushes, a"
                  + " row of paint pots in red, yellow, blue and green, a blue apron on a hook, a"
                  + " pair of orange scissors, a roll of purple paper, a white pot of glue, a box"
                  + " of crayons, a brown clay pot, a yellow stool.",
              List.of(
                  "the flower in the painting is blue instead of red.",
                  "the apron is red instead of blue.",
                  "the scissors are gone.",
                  "the roll of paper is pink instead of purple.",
                  "the pot of glue is gone.",
                  "the clay pot is gone.",
                  "the stool is green instead of yellow.",
                  "the red paint pot is orange instead of red.",
                  "the jar of brushes is gone.",
                  "the box of crayons is gone.",
                  "the palette is gone.",
                  "a grey mouse sits on the floor beside the stool.")),
          new Scene(
              "spooky",
              "On a spooky night",
              "🎃",
              "A friendly spooky night scene with nobody in it: a purple haunted house with"
                  + " yellow windows, an orange pumpkin with a smiling carved face, a black cat"
                  + " on a fence, a white ghost, a brown owl in a bare tree, three black bats in"
                  + " the sky, a big yellow full moon, a witch's black hat and a broomstick"
                  + " leaning on the fence, a green cauldron with bubbles, a spider on a web, a"
                  + " red toadstool, a lantern.",
              List.of(
                  "the pumpkin is gone; plain ground is where it was.",
                  "the cat is orange instead of black.",
                  "the ghost is gone; nothing is where it was.",
                  "the owl is gone from the tree.",
                  "one of the bats is gone; plain sky is where it was.",
                  "the moon is orange instead of yellow.",
                  "the witch's hat is purple instead of black.",
                  "the broomstick is gone from the fence.",
                  "the cauldron is red instead of green.",
                  "the spider is gone from the web.",
                  "the toadstool is blue instead of red.",
                  "the lantern is gone.")));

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
   * things. Changes that take something away come last, after the extras: asked to take one thing
   * away, the painter often takes its neighbours too, while it recolours and adds just what it is
   * asked.
   *
   * @param scene the scene
   * @param seed the puzzle's seed
   * @return its changes that recolour or add, the extras that fit any scene, then its changes that
   *     take something away; every one once
   */
  static List<String> shuffled(final Scene scene, final long seed) {
    final List<String> changes = new ArrayList<>(scene.changes());
    Collections.shuffle(changes, new Random(seed));
    final List<String> ordered = new ArrayList<>();
    changes.stream().filter(change -> !removes(change)).forEach(ordered::add);
    ordered.addAll(EXTRAS);
    changes.stream().filter(Scenes::removes).forEach(ordered::add);
    return ordered;
  }

  /** Whether a change takes something out of the picture ("the sun is gone ..."). */
  static boolean removes(final String change) {
    return change.contains(" gone");
  }
}
