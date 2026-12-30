# Everything a test needs. Sourced, not run.
set -euo pipefail
lib=$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)
source "$lib/check.sh"
source "$lib/device.sh"
source "$lib/guard.sh"
only_on_emulator
