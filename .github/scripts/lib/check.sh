# Small tools for tests. Sourced, not run.

# Ends the test with a reason. The runner prints the guard's log after it.
fail() {
  echo "    failed: $*" >&2
  exit 1
}

# Ends the test without a verdict, for things this Android version can't do.
skip() {
  echo "    skipped: $*"
  exit "$SKIPPED"
}

SKIPPED=77

# wait_until SECONDS COMMAND...   Repeats the command until it succeeds.
wait_until() {
  local deadline=$((SECONDS + $1))
  shift
  until "$@"; do
    ((SECONDS < deadline)) || return 1
    sleep 0.2
  done
}

# stays_true SECONDS COMMAND...   Succeeds when the command holds for the whole time.
stays_true() {
  local deadline=$((SECONDS + $1))
  shift
  while ((SECONDS < deadline)); do
    "$@" || return 1
    sleep 0.5
  done
}

not() { ! "$@"; }
