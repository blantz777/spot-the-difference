package com.lantz.spotdifference;

/**
 * Where one difference is, as shares of the picture's width and height.
 *
 * @param x its middle, from the left edge (0 to 1)
 * @param y its middle, from the top edge (0 to 1)
 * @param r how far it reaches from its middle, as a share of the picture's width
 */
public record Spot(double x, double y, double r) {}
