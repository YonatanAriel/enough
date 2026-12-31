# What the tests ask of the guard. Sourced, not run.

# Lets the guard write down what it sees. It keeps that to itself unless a developer asks through adb.
be_talkative() { shell setprop log.tag.Guard VERBOSE; }

switch_on() {
  shell settings put secure enabled_accessibility_services "$SERVICE"
  shell settings put secure accessibility_enabled 1
}

switch_off() { adb shell "settings put secure enabled_accessibility_services ''" </dev/null; }

is_bound() { [[ $(shell dumpsys accessibility) == *"Service[label=Enough"* ]]; }

guard_process() { shell pidof "$APP:guard" || true; }

guard_log() { adb logcat -d -v epoch -b main -s Guard:V </dev/null; }

# Which app was in front when, and what the guard did about it.
in_front_log() {
  adb logcat -d -v epoch -b main -b system -b events </dev/null |
    grep -E 'START u0|Displayed|Guard +:|wm_set_resumed_activity'
}

# Whether Android ended the guard or found that it didn't answer, and why.
guard_endings() { adb logcat -d -b events </dev/null | grep -E 'am_(anr|crash|kill|proc_died).*enough\.app' || true; }

forget_log() { adb logcat -b main -b system -b events -c </dev/null; }

# count_steps NAME   How often the guard took this step since the log was last cleared.
count_steps() { guard_log | grep -c "step $1" || true; }

has_taken_step() { (($(count_steps "$1") > 0)); }

has_read_rules() { [[ $(guard_log) == *"rules read"* ]]; }

# load_rules JSON   Only the debug build listens to this.
load_rules() {
  local packed answer
  forget_log
  packed=$(printf '%s' "$1" | base64 | tr -d '\n')
  answer=$(shell am broadcast -n "$APP/$APP.testing.RulesReceiver" --es rules "$packed")
  [[ $answer == *'data="loaded"'* ]] || fail "the rules were refused: $answer"
  wait_until 60 has_read_rules || fail "the guard didn't read the rules"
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
