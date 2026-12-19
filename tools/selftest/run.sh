#!/usr/bin/env bash
# Runs the Pets&Pals self-test for one Minecraft version, the way CI's "selftest" job does:
#   1. downloads and starts that version's VANILLA server on localhost (offline mode, flat world,
#      frozen time) - the same situation as a player joining any server
#   2. starts the dev client with -PselfTest, which joins it and runs selftest/SelfTest
#   3. stops the server and runs analyze.py over the log and screenshots
# Usage: tools/selftest/run.sh <mc version, e.g. 1.20.6>   (needs a display: use xvfb-run)
# Exit code is non-zero when any check failed. Output goes to selftest-out/<mc>/.
set -uo pipefail
MC="$1"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
OUT="$ROOT/selftest-out/$MC"
SRV="$ROOT/selftest-out/server-$MC"
RUN="$ROOT/versions/$MC/run"
mkdir -p "$OUT" "$SRV" "$RUN"
rm -rf "$RUN/screenshots" "$RUN/crash-reports"

# --- vanilla server ----------------------------------------------------------------------
META=$(curl -fsSL https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | jq -r --arg v "$MC" '.versions[] | select(.id==$v) | .url')
[ -n "$META" ] || { echo "unknown Minecraft version $MC"; exit 2; }
curl -fsSL "$META" -o "$SRV/version.json"
JAVA_MAJOR=$(jq -r '.javaVersion.majorVersion // 8' "$SRV/version.json")
[ -f "$SRV/server.jar" ] || curl -fsSL "$(jq -r '.downloads.server.url' "$SRV/version.json")" -o "$SRV/server.jar"

# the server's own Java: the version it asks for, else the next newer one installed
SERVER_JAVA=""
for v in $JAVA_MAJOR 16 17 21 25; do
  [ "$v" -lt "$JAVA_MAJOR" ] && continue
  var="JAVA_HOME_${v}_X64"
  if [ -n "${!var:-}" ]; then SERVER_JAVA="${!var}/bin/java"; break; fi
done
[ -n "$SERVER_JAVA" ] || SERVER_JAVA=java
echo "server: Minecraft $MC on $SERVER_JAVA (wants Java $JAVA_MAJOR)"

ver_ge() { [ "$(printf '%s\n%s\n' "$2" "$1" | sort -V | head -n1)" = "$2" ]; }
LEVEL_TYPE=flat; ver_ge "$MC" 1.19 && LEVEL_TYPE='minecraft\:flat'
echo "eula=true" > "$SRV/eula.txt"
cat > "$SRV/server.properties" <<PROPS
online-mode=false
white-list=false
enforce-whitelist=false
enforce-secure-profile=false
level-type=$LEVEL_TYPE
level-seed=4242
difficulty=peaceful
spawn-monsters=false
spawn-animals=false
spawn-npcs=false
generate-structures=false
view-distance=6
simulation-distance=6
spawn-protection=0
max-tick-time=-1
motd=pets-and-pals selftest
PROPS
: > "$SRV/console.txt"
( cd "$SRV" && tail -f console.txt | "$SERVER_JAVA" -Xmx1G -jar server.jar nogui > "$OUT/server.log" 2>&1 ) &
for i in $(seq 1 180); do grep -q "Done (" "$OUT/server.log" 2>/dev/null && break; sleep 1; done
grep -q "Done (" "$OUT/server.log" || { echo "server didn't start"; tail -50 "$OUT/server.log"; }
# steady pictures: no day/night, weather or mobs (old and new gamerule names; the wrong ones just error)
for cmd in "whitelist off" "time set 6000" "weather clear" \
           "gamerule doDaylightCycle false" "gamerule doWeatherCycle false" "gamerule doMobSpawning false" \
           "gamerule advance_time false" "gamerule advance_weather false" "gamerule spawn_mobs false"; do
  echo "$cmd" >> "$SRV/console.txt"
done

# --- client ------------------------------------------------------------------------------
# muted, no first-launch screens, no pause when the (virtual) window isn't focused
cat > "$RUN/options.txt" <<OPTS
onboardAccessibility:false
skipMultiplayerWarning:true
joinedFirstServer:true
tutorialStep:none
pauseOnLostFocus:false
soundCategory_master:0.0
guiScale:2
fov:0.0
narrator:0
OPTS
cd "$ROOT"
timeout 2400 ./gradlew ":$MC:runClient" -PselfTest --stacktrace > "$OUT/client.log" 2>&1
echo "client exited with $?"

# --- stop server, analyze ------------------------------------------------------------------
echo "stop" >> "$SRV/console.txt"
sleep 5
pkill -f "server.jar nogui" 2>/dev/null; pkill -f "tail -f console.txt" 2>/dev/null
mkdir -p "$OUT/screenshots"
cp "$RUN"/screenshots/st-*.png "$OUT/screenshots/" 2>/dev/null
cp -r "$RUN/crash-reports" "$OUT/" 2>/dev/null
python3 "$ROOT/tools/selftest/analyze.py" "$MC" "$OUT"
