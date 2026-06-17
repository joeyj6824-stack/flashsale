#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8081}"
USER_COUNT="${USER_COUNT:-100}"
PASSWORD="${PASSWORD:-password123}"
OUTPUT="${OUTPUT:-load-test/data/users.json}"

mkdir -p "$(dirname "$OUTPUT")"

echo "[]" > "$OUTPUT.tmp"
users=()

for i in $(seq 1 "$USER_COUNT"); do
  identifier="loaduser${i}@loadtest.local"
  ip="10.0.$((i / 256)).$((i % 256))"

  curl -sf -X POST "${BASE_URL}/auth/register" \
    -H "Content-Type: application/json" \
    -H "X-Forwarded-For: ${ip}" \
    -d "{\"identifier\":\"${identifier}\",\"password\":\"${PASSWORD}\"}" > /dev/null

  users+=("{\"identifier\":\"${identifier}\",\"password\":\"${PASSWORD}\"}")

  if (( i % 50 == 0 )); then
    echo "Seeded ${i}/${USER_COUNT} users"
  fi
done

{
  echo '['
  for idx in "${!users[@]}"; do
    if (( idx > 0 )); then echo ','; fi
    echo -n "  ${users[$idx]}"
  done
  echo
  echo ']'
} > "$OUTPUT"
rm -f "$OUTPUT.tmp"
echo "Wrote ${USER_COUNT} users to ${OUTPUT}"
