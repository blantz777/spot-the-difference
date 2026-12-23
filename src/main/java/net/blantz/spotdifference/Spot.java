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

/**
 * Where one difference is, as shares of the picture's width and height.
 *
 * @param x its middle, from the left edge (0 to 1)
 * @param y its middle, from the top edge (0 to 1)
 * @param r how far it reaches from its middle, as a share of the picture's width
 */
public record Spot(double x, double y, double r) {}
