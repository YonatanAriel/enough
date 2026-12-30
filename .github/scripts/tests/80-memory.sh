#!/usr/bin/env bash
# The guard's process stays small, also after a lot of work.
source "$(dirname "$0")/../lib/all.sh"

BUDGET_KB=$((60 * 1024))
report=$(shell dumpsys meminfo "$APP:guard")
used=$(sed -nE 's/^ *TOTAL( PSS:)? +([0-9]+).*/\2/p' <<<"$report" | sed -n 1p)
[[ -n $used ]] || fail "no report: $report"
echo "    $((used / 1024)) MB of $((BUDGET_KB / 1024)) MB"
((used <= BUDGET_KB)) || fail "too much memory"
