# What the tests ask of the guard. Sourced, not run.

switch_on() {
  shell settings put secure enabled_accessibility_services "$SERVICE"
  shell settings put secure accessibility_enabled 1
}

switch_off() { adb shell "settings put secure enabled_accessibility_services ''" </dev/null; }

is_bound() { [[ $(shell dumpsys accessibility) == *"Service[label=Enough"* ]]; }

guard_process() { shell pidof "$APP:guard" || true; }

guard_log() { adb logcat -d -v epoch -b main -s Guard:V </dev/null; }

forget_log() { adb logcat -b main -b system -c </dev/null; }

# count_steps NAME   How often the guard took this step since the log was last cleared.
count_steps() { guard_log | grep -c "step $1" || true; }

has_taken_step() { (($(count_steps "$1") > 0)); }

# load_rules JSON   Only the debug build listens to this.
load_rules() {
  local packed answer
  packed=$(printf '%s' "$1" | base64 | tr -d '\n')
  answer=$(shell am broadcast -n "$APP/$APP.testing.RulesReceiver" --es rules "$packed")
  [[ $answer == *'data="loaded"'* ]] || fail "the rules were refused: $answer"
  sleep 1
}

no_rules() { load_rules "$(rules '')"; }

# rules RULES [SECTIONS]   Both are JSON lists without their brackets.
rules() { printf '{"version":1,"rules":[%s],"sections":[%s]}' "$1" "${2:-}"; }

limit() { printf '{"id":"limit","name":"Limit","apps":["%s"],"limit":{"minutes":%d}}' "$1" "$2"; }

site_limit() { printf '{"id":"site","name":"Site","sites":["%s"],"limit":{"minutes":%d}}' "$1" "$2"; }

# hours APP START END   In minutes after midnight, every day.
hours() {
  local days='"MONDAY","TUESDAY","WEDNESDAY","THURSDAY","FRIDAY","SATURDAY","SUNDAY"'
  printf '{"id":"hours","name":"Hours","apps":["%s"],"blockedHours":[{"days":[%s],"startMinute":%d,"endMinute":%d}]}' \
    "$1" "$days" "$2" "$3"
}

minute_now() {
  local time
  time=$(shell date +%H:%M)
  echo $((10#${time%:*} * 60 + 10#${time#*:}))
}
