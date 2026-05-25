#!/usr/bin/env bash
set -u

HOST="${KEYCLOAK_HOST:-auth-dev.lukakanjir.com}"
REALM="${KEYCLOAK_REALM:-terminko-dev}"
MODE="${1:-}"
FAILURES=0

usage() {
  cat <<EOF
Usage:
  $0 public [host] [realm]
  $0 admin  [host] [realm]

Examples:
  $0 public
  $0 admin
  $0 public auth-dev.lukakanjir.com terminko-dev

Modes:
  public  Run from a normal public network. Admin/master paths should be blocked.
  admin   Run from an admin device using Tailscale/hosts override. Admin/master paths should be reachable.

Environment defaults:
  KEYCLOAK_HOST=$HOST
  KEYCLOAK_REALM=$REALM
EOF
}

if [[ "$MODE" != "public" && "$MODE" != "admin" ]]; then
  usage
  exit 2
fi

if [[ $# -ge 2 ]]; then
  HOST="$2"
fi

if [[ $# -ge 3 ]]; then
  REALM="$3"
fi

BASE_URL="https://${HOST}"

supports_color() {
  [[ -t 1 && -z "${NO_COLOR:-}" ]]
}

green() {
  if supports_color; then printf '\033[32m%s\033[0m' "$*"; else printf '%s' "$*"; fi
}

red() {
  if supports_color; then printf '\033[31m%s\033[0m' "$*"; else printf '%s' "$*"; fi
}

yellow() {
  if supports_color; then printf '\033[33m%s\033[0m\n' "$*"; else printf '%s\n' "$*"; fi
}

status_matches() {
  local code="$1"
  local expected="$2"

  case "$expected" in
    200)
      [[ "$code" == "200" ]]
      ;;
    blocked)
      [[ "$code" == "401" || "$code" == "403" || "$code" == "404" ]]
      ;;
    reachable)
      [[ "$code" != "000" && "$code" != "401" && "$code" != "403" && "$code" != "404" ]]
      ;;
    *)
      return 1
      ;;
  esac
}

explain_expected() {
  case "$1" in
    200) printf "200" ;;
    blocked) printf "401/403/404" ;;
    reachable) printf "not 401/403/404" ;;
    *) printf "%s" "$1" ;;
  esac
}

check_endpoint() {
  local label="$1"
  local path="$2"
  local expected="$3"
  local url="${BASE_URL}${path}"
  local tmp
  local result
  local code
  local remote_ip
  local ssl_verify
  local status_text

  tmp="$(mktemp)"
  result="$(curl -L -sS -o "$tmp" -w '%{http_code} %{remote_ip} %{ssl_verify_result}' --max-time 15 "$url" 2>/dev/null || true)"
  rm -f "$tmp"

  code="$(printf '%s' "$result" | awk '{print $1}')"
  remote_ip="$(printf '%s' "$result" | awk '{print $2}')"
  ssl_verify="$(printf '%s' "$result" | awk '{print $3}')"

  if [[ -z "$code" ]]; then
    code="000"
  fi

  if status_matches "$code" "$expected"; then
    status_text="$(green "PASS")"
  else
    status_text="$(red "FAIL")"
    FAILURES=$((FAILURES + 1))
  fi

  printf '  %b  %-28s %-68s got=%s expected=%s remote_ip=%s tls_verify=%s\n' \
    "$status_text" "$label" "$path" "$code" "$(explain_expected "$expected")" "${remote_ip:--}" "${ssl_verify:--}"
}

echo "Keycloak access check"
echo "  mode:  $MODE"
echo "  host:  $HOST"
echo "  realm: $REALM"
echo

if command -v getent >/dev/null 2>&1; then
  echo "DNS resolution:"
  getent hosts "$HOST" | sed 's/^/  /' || true
  echo
else
  yellow "getent not found; skipping DNS resolution output."
  echo
fi

if [[ "$MODE" == "public" ]]; then
  check_endpoint "dev realm metadata" "/realms/${REALM}/.well-known/openid-configuration" "200"
  check_endpoint "admin root" "/admin/" "blocked"
  check_endpoint "admin console" "/admin/master/console/" "blocked"
  check_endpoint "master metadata" "/realms/master/.well-known/openid-configuration" "blocked"
  check_endpoint "master 3p cookies" "/realms/master/protocol/openid-connect/3p-cookies/step1.html" "blocked"
else
  check_endpoint "dev realm metadata" "/realms/${REALM}/.well-known/openid-configuration" "200"
  check_endpoint "admin root" "/admin/" "reachable"
  check_endpoint "admin console" "/admin/master/console/" "reachable"
  check_endpoint "master metadata" "/realms/master/.well-known/openid-configuration" "200"
  check_endpoint "master 3p cookies" "/realms/master/protocol/openid-connect/3p-cookies/step1.html" "200"
fi

echo
echo "Notes:"
echo "  public mode should be run from a device/network without the Tailscale hosts override."
echo "  admin mode should be run from an admin device where ${HOST} resolves to the VPS Tailscale IP."
echo "  tls_verify=0 means curl accepted the TLS certificate."

echo
if [[ "$FAILURES" -eq 0 ]]; then
  green "All checks passed."
  echo
  exit 0
fi

red "${FAILURES} check(s) failed."
echo
exit 1
