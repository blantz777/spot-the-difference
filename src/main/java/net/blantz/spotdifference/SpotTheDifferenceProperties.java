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

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Spot the Difference's settings ({@code spot-the-difference.*}).
 *
 * @param artUrl the router's picture endpoint
 * @param artTimeoutSeconds how long one picture may take, waiting in the router's line included
 * @param width the pictures' width in pixels
 * @param height the pictures' height in pixels
 * @param puzzlesDir where finished puzzles are kept
 * @param dailyKept how many days' puzzles are kept; older ones are deleted
 * @param maxPuzzles how many puzzles made by hand are kept before a new one is refused
 * @param maxWaiting how many puzzles may wait to be painted at once
 */
@ConfigurationProperties(prefix = "spot-the-difference")
public record SpotTheDifferenceProperties(
    @DefaultValue("http://localhost:8080/v1/images/art") String artUrl,
    @DefaultValue("900") long artTimeoutSeconds,
    @DefaultValue("1024") int width,
    @DefaultValue("768") int height,
    @DefaultValue("puzzles") String puzzlesDir,
    @DefaultValue("60") int dailyKept,
    @DefaultValue("40") int maxPuzzles,
    @DefaultValue("4") int maxWaiting) {}
