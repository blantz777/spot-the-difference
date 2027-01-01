# Spot the Difference

![Spot the Difference: a scene is painted, a few things are changed, only the patches that differ are pasted in, and that is the puzzle](docs/banner.svg)

![Today's puzzle, At the playground: two pictures side by side, two of the four differences found and ringed in both](docs/puzzle.jpg)

Two pictures that look the same, with a few things changed in the second. A new puzzle is painted
every day; tap a difference in either picture to ring it, or print the pair.

**Try it: [www.blantz.net/spot](https://www.blantz.net/spot/)**

Status: built 2026-12-14; in Forgejo, CI and cluster-build the same day, under launchd on defiant
(`net.blantz.spot-the-difference`) and public at `https://www.blantz.net/spot/` since 2026-12-15; port 8094; a container on `mini1` since 2026-12-17.

## How a puzzle is made

1. The scene is painted once (`ArtClient.scene`: the router's `/v1/images/art`, kind `slide`,
   Z-Image Turbo, about 50 s). There are 38 scenes (`Scenes`: farm, beach, playground, space,
   sea, toy shop, garden, snow, and thirty more since 2026-12-25, from jungle to spooky night),
   each a fixed description with twelve changes that suit it. Their number is no multiple of
   three, so a scene comes round at every level.
2. For one change at a time the painter is shown the scene and asked to paint it again with only
   that changed (`ArtClient.changed`: kind `poster`, FLUX.2 klein 4B, about 28 s). The painter
   never keeps the rest exactly, so its picture is not used as it is.
3. `Differences` compares the two: smoothed colours, a pixel counts when a channel differs by more
   than 45, specks are dropped, pixels near each other are joined, and each connected group that
   is big enough for the level and no wider than a detail is a patch. The painter often changes
   more than it was asked (a flag goes when the boat goes); every patch is a difference of its
   own.
4. `Assembly` pastes only the patches, feathered at the edge, into a copy of the scene. Everything
   else in the second picture is the first picture's own pixels, so there is nothing to find but
   the differences. A patch closer than 8 pixels to one already taken is left out (30 until
   2026-12-26, when a big recolour shut out the things beside it), and one changed picture gives
   two differences at most.
5. This goes on until the level's number is found or the changes run out: the scene's changes
   that recolour or add, in the puzzle's own order, then four that fit any scene, then the
   scene's changes that take something away. Those come last, and one counts only when its
   picture differs in a single place (since 2026-12-26): asked to take one thing away, the
   painter often takes its neighbours or parts of them too, which left a giraffe without its
   head. Three or more is a puzzle; fewer fails.

| Level  | Differences | Smallest patch |
|--------|-------------|----------------|
| Easy   | 4           | 0.18% of the picture |
| Medium | 6           | 0.10%          |
| Hard   | 8           | 0.05%          |

A puzzle takes 3 to 8 minutes, which is why there is one a day and not one per visitor. The
2026-12-14 beach puzzle (Hard) got 7 differences from 12 changes.

## A puzzle a day

`Daily` looks every five minutes (first 20 s after start) whether today's puzzle is there, and if
not has it painted: the date picks the scene (day number mod 38, the number of scenes) and the level (mod 3). A failed
try moves on to the next scene, four tries a day. The newest `daily-kept` (60) days are kept.
The date is this machine's own.

The owner can also have a puzzle painted now ("Make one now": scene, level, title) and delete
puzzles. The owner is defiant: open `http://10.0.1.252:8094/` in a browser there (the app runs on
`mini1` since 2026-12-17, and defiant counts as the owner through `cluster.web.trusted`,
cluster-build#69). Everyone else, through the
reverse proxy or from another machine on the home network, is a visitor: no form, 403 on making
and deleting (cluster-build#44).

## The page

![At home: the puzzles to play, and the form to have one painted now, with 38 scenes and three levels](docs/home.jpg)

- Opens on today's puzzle; "More puzzles" lists the earlier days and the ones the owner had made. A
  puzzle's address (`?p=<id>`) brings it back.
- A tap inside a difference's ring (a little slack around it) rings it in both pictures; a tap
  elsewhere shows a cross for a moment. Start over, Show me (the rest, dashed), Print (both
  pictures, no rings).
- All paths are relative, so it works under a path of another site (`/spot/`) with nothing set.

## API

- `GET /api/choices` → `{scenes, levels, limits, make}`; `make` says whether this visitor may.
- `GET /api/today` → `{day, stage}`: `DONE` with the puzzle, `WAITING`/`PAINTING` with `found`
  and `wanted`, or `NONE`.
- `GET /api/puzzles` → the kept puzzles, newest first. `GET /api/puzzles/{id}` → a puzzle
  (`id, scene, level, title, day, spots, created, mine`) or one on its way (`stage, found, wanted,
  ahead, error`). A spot is `{x, y, r}`: its centre as shares of width and height, its radius as
  a share of the width.
- `GET /api/puzzles/{id}/first`, `/second` → the JPEGs.
- `POST /api/puzzles` `{scene, level, title}` → 202 `{id}`; `DELETE /api/puzzles/{id}`. Home
  network only.

## Build and run

    ./gradlew check       # Java and page tests, coverage gates, PMD, Spotless, ArchUnit
    ./gradlew bootJar && java -jar build/libs/spot-the-difference-1.0.0.jar   # http://localhost:8094

Settings are `spot-the-difference.*` in `application.properties`; puzzles are folders in
`~/ai-env/spot-the-difference/puzzles` (`puzzle.json`, `first.jpg`, `second.jpg`). The art server
paints one picture at a time for Music Maker, Poster Maker and this app alike, so a puzzle being
painted makes their pictures wait. `run.sh` runs it locally. A container on `mini1` since 2026-12-17 (cluster-build#56): `cluster-build/ops/container-deploy.sh spot-the-difference` checks, builds the image if it isn't in the registry, starts it and smoke-tests it (`smoke.sh spot-the-difference`); `--rollback` goes back one image, `--list` shows them. The stack is `cluster-build/ops/containers/mini1/spot-the-difference/compose.yml`. The original on defiant is stopped; its `deploy.sh`, `restart.sh` and `deploy/` plist stay only until the week-later clean-up, and `deploy.sh` no longer works.

## Not done

- GitHub mirror; installing the new Prometheus and Alloy entries on mini3 and defiant.
- Hard does not always reach eight differences. One change can give two rings on one thing (a
  scarf's two loops), and a recolour is sometimes painted as a second thing (a blue windmill
  over the barn).
- A scene of the visitor's own words. The thirty scenes added 2026-12-25 are tried only as
  their days come: one whose changes the painter does not make fails, and the day moves on to
  the next scene.

## Licence

This project is licensed under the GNU General Public License, version 3 or later (GPL-3.0-or-later). See [LICENSE](LICENSE).
