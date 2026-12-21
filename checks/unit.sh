set -e
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" checks/unit/android/*/*.java app/src/main/java/com/mendelspea/focus/{State,ScheduleReceiver}.java checks/unit/com/mendelspea/focus/*.java
java -cp "$out" com.mendelspea.focus.Check
java -cp "$out" com.mendelspea.focus.Routines
