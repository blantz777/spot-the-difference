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
