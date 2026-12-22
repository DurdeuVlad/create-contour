#!/usr/bin/env bash
# Two real clients on a running dedicated server: each paints, writes a
# sign or opens a door, and has to see what the other one did.
#
# Usage: two_players.sh <host:port> <file the server reads commands from>
# The server needs online-mode=false and a flat world; the scene is built
# at 0 -60 0.
set -uo pipefail
cd "$(dirname "$0")/.."
SERVER="$1"; CONSOLE="$2"
say() { printf '%s\n' "$@" >> "$CONSOLE"; }
OPTS='onboardAccessibility:false\nskipMultiplayerWarning:true\ntutorialStep:none\nrenderDistance:4\npauseOnLostFocus:false\n'

say 'forceload add 0 0' \
  'setblock 0 -60 0 create_contour:contour_stairs' \
  'setblock 1 -60 0 create_contour:contour_sign' \
  'setblock 2 -60 0 create_contour:contour_door[half=lower]' \
  'setblock 2 -59 0 create_contour:contour_door[half=upper]' \
  'setworldspawn 1 -60 2' 'gamerule spawnRadius 0' \
  'defaultgamemode survival'
# Both clients share these files; make them before the two builds race.
./gradlew prepareTwoPlayersRun --offline -q >/dev/null 2>&1
for role in a b; do
  mkdir -p "run-two-players-$role"
  printf "$OPTS" > "run-two-players-$role/options.txt"
  LIBGL_ALWAYS_SOFTWARE=1 timeout 300 xvfb-run -a ./gradlew runTwoPlayers \
    -Prole=$role -Pserver="$SERVER" --offline \
    --project-cache-dir ".gradle/two-players-$role" \
    > "run-two-players-$role/run.log" 2>&1 &
done
for i in $(seq 1 25); do
  say 'item replace entity Player_a weapon.mainhand with oak_planks 4' \
    'item replace entity Player_b weapon.mainhand with copper_block 4'
  sleep 6
  [ -z "$(jobs -r)" ] && break
done
wait
grep -ah 'contour-two-players' run-two-players-[ab]/run.log | sort -u
for role in a b; do
  grep -aq "$role COMPLETE" "run-two-players-$role/run.log" || {
    echo "FAIL: player $role did not finish"; exit 1; }
done
echo "PASS: both players saw each other's changes"
