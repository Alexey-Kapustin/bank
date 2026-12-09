#!/bin/sh
set -eu
case "${SERVICE:-}" in
  ""|*[!a-z]*) exit 2 ;;
esac
test -x "/app/$SERVICE/bin/$SERVICE"
export JAVA_OPTS="${JAVA_OPTS:-} -XX:MaxRAMPercentage=70"
exec "/app/$SERVICE/bin/$SERVICE"
