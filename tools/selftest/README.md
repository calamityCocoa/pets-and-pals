# Self-test: automated bug testing on every Minecraft version

CI's `selftest` job (in `.github/workflows/build.yml`) runs this on all ten supported versions
on every push and pull request. Nothing here uses AI: the checks are assertions in the game and
pixel arithmetic on the screenshots.

1. `run.sh <mc>` starts that version's **vanilla** server on localhost (offline, flat world,
   frozen time, no mobs) and the dev client with `-PselfTest`, which joins it.
2. `SelfTest.java` (in `src/client/.../selftest`) then, for **every species**: switches with
   `/pals species`, checks the pet appears, stays, is in the world and has a renderer, takes a
   picture of it in first person and in both F5 views (behind and front), names it with `/pals name` and checks the name shows, opens the Menagerie
   (layout check + picture), and tries **every skin** `/pals skin` offers (picture each).
   After that: `/pals pet on|off`, `/pals tp`, `/pals help`, short names, an unknown species,
   Call Pet, the toggle, pets walking back by themselves, every Menagerie tab, the mob picker
   and the config screen. One `[PNP-SELFTEST] PASS|FAIL <test>` line per check.
3. `analyze.py` reads the log and pictures: failures, crashes (with the step it died in),
   exceptions through Pets&Pals code, pets that aren't actually drawn (compared with an empty
   world picture), missing-texture magenta, black frames, skins that look identical. It writes a
   short `report.md` and contact sheets with the suspicious pictures outlined in red.

Reading results: the job summary on GitHub shows each version's report. From a terminal,
`tools/selftest/fetch.py <run id | branch> [--flagged] [--sheets]` prints just the reports and
saves only the flagged pictures or the overview sheets, so you never download hundreds of shots.

Run it yourself (Linux, needs `xvfb-run`, `jq`, Pillow): `xvfb-run -a tools/selftest/run.sh 1.20.6`.
