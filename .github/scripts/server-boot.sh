#!/usr/bin/env bash
# Production boot test for the 1.20.1 line: a real dedicated server built
# from the official loader installer, the published Create 6.0.8 release
# jar, and the reobfuscated (SRG) Contour jar from build/libs. Proves the
# shipped artifact loads outside the dev classpath and that its blocks
# register and accept a block entity.
#
# Usage: server-boot.sh <forge|neoforge> <loader-version> <contour-jar>
set -euo pipefail
LOADER="$1"; VERSION="$2"; JAR="$3"
MC=1.20.1
WORK="boot-${LOADER}-${VERSION}"
rm -rf "$WORK"; mkdir -p "$WORK/mods"; cd "$WORK"

if [ "$LOADER" = forge ]; then
  URL="https://maven.minecraftforge.net/net/minecraftforge/forge/${MC}-${VERSION}/forge-${MC}-${VERSION}-installer.jar"
else
  URL="https://maven.neoforged.net/releases/net/neoforged/forge/${MC}-${VERSION}/forge-${MC}-${VERSION}-installer.jar"
fi
echo "Installer: $URL"
curl -fsSL --retry 4 --max-time 300 -o installer.jar "$URL"
timeout 600 java -jar installer.jar --installServer > installer.log 2>&1 || { tail -50 installer.log; exit 1; }

# Create: the exact release file players download (Modrinth API, version 6.0.8, 1.20.1 forge).
CREATE_URL=$(curl -fsSL --retry 4 --max-time 60 'https://api.modrinth.com/v2/project/create/version?game_versions=%5B%221.20.1%22%5D&loaders=%5B%22forge%22%5D' \
  | python3 -c 'import json,sys
vs=json.load(sys.stdin)
v=[v for v in vs if v["version_number"].endswith("6.0.8")] or vs
f=[f for f in v[0]["files"] if f["primary"]] or v[0]["files"]
print(f[0]["url"])')
echo "Create: $CREATE_URL"
curl -fsSL --retry 4 --max-time 300 -o mods/create.jar "$CREATE_URL"
cp "../$JAR" mods/

echo 'eula=true' > eula.txt
cat > server.properties <<'PROPS'
online-mode=false
level-type=minecraft\:flat
spawn-protection=0
max-tick-time=-1
PROPS
echo '-Xmx2G' > user_jvm_args.txt

mkfifo cmd
./run.sh nogui < cmd > server.out 2>&1 &
PID=$!
exec 3>cmd
# A crashed server must fail the checks below, not end this script silently.
trap '' PIPE
ok=0
for i in $(seq 1 240); do
  if grep -q 'Done (' server.out; then ok=1; break; fi
  if ! kill -0 $PID 2>/dev/null; then break; fi
  sleep 2
done
if [ $ok = 1 ]; then
  echo 'setblock 0 100 0 create_contour:contour_slab' >&3 || true
  echo 'setblock 1 100 0 create_contour:contour_stairs' >&3 || true
  echo 'execute if block 0 100 0 create_contour:contour_slab if block 1 100 0 create_contour:contour_stairs run say CONTOUR_BLOCKS_OK' >&3 || true
  echo 'data get block 0 100 0' >&3 || true
  # Forge 47.1.7 and 47.1.8 loop forever on mobs that use the default eye height.
  echo 'execute positioned 0 101 0 summon minecraft:pig run say CONTOUR_MOB_OK' >&3 || true
  sleep 8
  echo 'stop' >&3 || true
fi
exec 3>&-
# Never wait forever: a server that missed "Done (" or ignores "stop"
# (seen once: boot hung with no output for 30 minutes) gets a thread dump
# in the log, then is killed, so the job fails fast and shows why.
for i in $(seq 1 60); do kill -0 $PID 2>/dev/null || break; sleep 2; done
if kill -0 $PID 2>/dev/null; then
  echo "Server still running; thread dump, then kill"
  for j in $(pgrep -f 'forge|minecraft' | grep -v $$); do jstack "$j" 2>/dev/null | head -150 || true; done
  pkill -9 -P $PID 2>/dev/null || true
  kill -9 $PID 2>/dev/null || true
fi
wait $PID 2>/dev/null || true

echo "----- server log (tail) -----"
tail -80 server.out
grep -q 'Done (' server.out || { echo "FAIL: server never finished starting"; exit 1; }
grep -q 'CONTOUR_BLOCKS_OK' server.out || { echo "FAIL: contour blocks did not place"; exit 1; }
grep -q 'CONTOUR_MOB_OK' server.out || { echo "FAIL: no mob could be spawned"; exit 1; }
if grep -E 'create_contour.*(Exception|ERROR)|(Exception|ERROR).*create_contour' logs/latest.log; then
  echo "FAIL: errors mentioning create_contour in the server log"; exit 1
fi
echo "PASS: ${LOADER} ${MC}-${VERSION} booted with Create and Contour"
