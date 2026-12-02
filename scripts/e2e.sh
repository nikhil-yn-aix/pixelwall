#!/usr/bin/env bash
export MSYS_NO_PATHCONV=1
set -uo pipefail

PORT="${PORT:-8080}"
BASE="http://localhost:${PORT}"
NS="pixelwall"
failures=0

pass() { echo "PASS  $1"; }
fail() { echo "FAIL  $1"; failures=$((failures + 1)); }

expect_code() {
    local name="$1" expected="$2" actual="$3"
    if [ "$actual" = "$expected" ]; then pass "$name"; else fail "$name (expected $expected, got $actual)"; fi
}

expect_match() {
    local name="$1" pattern="$2" text="$3"
    if echo "$text" | grep -q -- "$pattern"; then pass "$name"; else fail "$name (no match for $pattern)"; fi
}

json_post() { # path body [extra curl args...] -> prints "<status> <body>"
    local path="$1" body="$2"
    shift 2
    curl -s -w ' %{http_code}' -X POST -H 'Content-Type: application/json' -d "$body" "$@" "${BASE}${path}"
}

status_of() { echo "${1##* }"; }
body_of() { echo "${1% *}"; }

register_and_login() { # user -> prints token
    json_post /auth/register "{\"username\":\"$1\",\"password\":\"secret123\"}" >/dev/null
    body_of "$(json_post /auth/login "{\"username\":\"$1\",\"password\":\"secret123\"}")" | grep -oE '"token":"[^"]+' | cut -d'"' -f4
}

paint() { # token x y color [extra header]
    curl -s -o /dev/null -w '%{http_code}' -X POST -H 'Content-Type: application/json' \
        -H "Authorization: Bearer $1" ${5:+-H "$5"} \
        -d "{\"x\":$2,\"y\":$3,\"color\":\"$4\"}" "${BASE}/api/pixel"
}

wait_for() { # seconds command...
    local seconds="$1"
    shift
    for _ in $(seq 1 "$seconds"); do
        if "$@" >/dev/null 2>&1; then return 0; fi
        sleep 1
    done
    return 1
}

if ! curl -fs -o /dev/null "${BASE}/api/canvas"; then
    kubectl -n "$NS" port-forward svc/api-gateway "${PORT}:80" >/dev/null &
    forward_pid=$!
    trap 'kill "$forward_pid" 2>/dev/null || true' EXIT
    wait_for 30 curl -fs -o /dev/null "${BASE}/api/canvas" || { echo "Cannot reach the gateway on ${BASE}"; exit 1; }
fi

echo "--- Deployment and service discovery"
registry="$(kubectl get --raw "/api/v1/namespaces/${NS}/services/discovery-server:8761/proxy/eureka/apps")"
for app in API-GATEWAY AUTH-SERVICE CANVAS-SERVICE LEADERBOARD-SERVICE; do
    expect_match "$app is registered in Eureka" "\"name\":\"${app}\"" "$registry"
done
expect_match "frontend page loads through the gateway" "Pixel Wall" "$(curl -fsS "${BASE}/")"
expect_match "canvas is public and returns the grid" '"size":32' "$(curl -fsS "${BASE}/api/canvas")"

echo "--- Security at the gateway"
alice="alice$RANDOM"
bob="bob$RANDOM"
expect_code "registering a user succeeds" 201 "$(status_of "$(json_post /auth/register "{\"username\":\"$alice\",\"password\":\"secret123\"}")")"
expect_code "registering the same name again is refused" 409 "$(status_of "$(json_post /auth/register "{\"username\":\"$alice\",\"password\":\"secret123\"}")")"
expect_code "wrong password is refused" 401 "$(status_of "$(json_post /auth/login "{\"username\":\"$alice\",\"password\":\"nope-nope\"}")")"
expect_code "painting without a token is refused" 401 "$(curl -s -o /dev/null -w '%{http_code}' -X POST -H 'Content-Type: application/json' -d '{"x":1,"y":1,"color":"#E50000"}' "${BASE}/api/pixel")"
expect_code "painting with a forged token is refused" 401 "$(paint "eyJhbGciOiJIUzI1NiJ9.e30.forged" 1 1 '#E50000')"
expect_code "internal endpoints are not reachable" 401 "$(curl -s -o /dev/null -w '%{http_code}' "${BASE}/internal/rank/${alice}")"
alice_token="$(register_and_login "$alice")"
bob_token="$(register_and_login "$bob")"
[ -n "$alice_token" ] && pass "login returns a token" || fail "login returns a token"

echo "--- Canvas rules"
expect_code "painting with a valid token succeeds" 200 "$(paint "$alice_token" 31 31 '#00D3DD')"
expect_match "painted pixel shows up on the canvas" '"31:31":"#00D3DD"' "$(curl -fsS "${BASE}/api/canvas")"
expect_code "painting again right away is rate limited" 429 "$(paint "$alice_token" 30 30 '#00D3DD')"
expect_code "invalid colour is rejected" 400 "$(paint "$bob_token" 1 1 '#123456')"
expect_code "out of bounds pixel is rejected" 400 "$(paint "$bob_token" 99 1 '#E50000')"

echo "--- Asynchronous event and synchronous call"
score_of() { kubectl -n "$NS" exec deploy/valkey-leaderboard -- sh -c "valkey-cli -a \"\$VALKEY_PASSWORD\" --no-auth-warning zscore pixelwall:scores '$1'" 2>/dev/null; }
has_alice() { [ -n "$(score_of "$alice")" ]; }
if wait_for 15 has_alice; then pass "paint event reaches the leaderboard through RabbitMQ"; else fail "paint event reaches the leaderboard through RabbitMQ"; fi
sleep 5
expect_code "forged X-User header is ignored (bob paints as bob)" 200 "$(paint "$bob_token" 29 29 '#E50000' 'X-User: admin')"
sleep 2
if [ -n "$(score_of admin)" ]; then fail "forged X-User header is ignored"; else pass "no score was recorded for the forged user"; fi
sleep 4
second="$(json_post /api/pixel '{"x":2,"y":2,"color":"#0000EA"}' -H "Authorization: Bearer ${alice_token}")"
expect_match "synchronous rank call is returned with the paint result" '"standing":{"rank"' "$second"

echo "--- Each service has its own database"
keys_of() { kubectl -n "$NS" exec "deploy/$1" -- sh -c 'valkey-cli -a "$VALKEY_PASSWORD" --no-auth-warning keys "pixelwall:*"' 2>/dev/null; }
canvas_keys="$(keys_of valkey-canvas)"
leaderboard_keys="$(keys_of valkey-leaderboard)"
auth_keys="$(keys_of valkey-auth)"
expect_match "canvas database holds the canvas" "pixelwall:canvas" "$canvas_keys"
expect_match "leaderboard database holds the scores" "pixelwall:scores" "$leaderboard_keys"
expect_match "auth database holds the users" "pixelwall:user:${alice}" "$auth_keys"
if echo "$canvas_keys" | grep -qE "pixelwall:(scores|user)" || echo "$leaderboard_keys" | grep -qE "pixelwall:(canvas|user)" || echo "$auth_keys" | grep -qE "pixelwall:(canvas|scores)"; then
    fail "databases are separate"
else
    pass "databases are separate, no service sees another one's data"
fi

echo "--- Load balancing"
pods_seen="$(for _ in $(seq 1 60); do
    curl -s -D - -o /dev/null "${BASE}/api/canvas" | tr -d '\r' | awk -F': ' 'tolower($1)=="x-served-by"{print $2}'
done | sort -u | wc -l)"
if [ "$pods_seen" -ge 2 ]; then pass "requests are balanced across canvas pods (saw $pods_seen)"; else fail "requests are balanced across canvas pods (saw $pods_seen)"; fi

echo "--- Resilience: leaderboard-service goes down"
kubectl -n "$NS" scale deployment/leaderboard-service --replicas=0 >/dev/null
wait_for 60 sh -c "[ -z \"\$(kubectl -n $NS get pods -l app=leaderboard-service -o name)\" ]"
sleep 18
carol="carol$RANDOM"
carol_token="$(register_and_login "$carol")"
down="$(curl -s -w ' %{http_code}' -X POST -H 'Content-Type: application/json' -H "Authorization: Bearer ${carol_token}" -d '{"x":5,"y":5,"color":"#02BE01"}' "${BASE}/api/pixel")"
expect_code "painting still works while leaderboard is down" 200 "$(status_of "$down")"
expect_match "paint result has no rank while leaderboard is down" '"standing":null' "$down"
expect_code "canvas still answers while leaderboard is down" 200 "$(curl -s -o /dev/null -w '%{http_code}' "${BASE}/api/canvas")"
expect_code "login still works while leaderboard is down" 200 "$(status_of "$(json_post /auth/login "{\"username\":\"$carol\",\"password\":\"secret123\"}")")"
lb_code="$(curl -s -o /dev/null -w '%{http_code}' "${BASE}/api/leaderboard")"
if [ "$lb_code" -ge 500 ]; then pass "only the leaderboard fails (gateway answers $lb_code)"; else fail "leaderboard should be unavailable (got $lb_code)"; fi

echo "--- Resilience: events wait in the queue and are delivered after recovery"
kubectl -n "$NS" scale deployment/leaderboard-service --replicas=1 >/dev/null
kubectl -n "$NS" rollout status deployment/leaderboard-service --timeout=180s >/dev/null 2>&1
has_carol() { [ -n "$(score_of "$carol")" ]; }
if wait_for 60 has_carol; then pass "score for the paint made during the outage appears after recovery"; else fail "score for the paint made during the outage appears after recovery"; fi

echo "--- Resilience: a canvas pod is deleted"
victim="$(kubectl -n "$NS" get pods -l app=canvas-service -o jsonpath='{.items[0].metadata.name}')"
kubectl -n "$NS" delete pod "$victim" --wait=false >/dev/null
survived=true
for _ in $(seq 1 20); do
    ok=false
    for _ in 1 2 3 4 5; do
        if [ "$(curl -s -o /dev/null -w '%{http_code}' "${BASE}/api/canvas")" = "200" ]; then ok=true; break; fi
        sleep 0.3
    done
    [ "$ok" = true ] || survived=false
done
if [ "$survived" = true ]; then pass "site stays up while a canvas pod is deleted"; else fail "site stays up while a canvas pod is deleted"; fi
if kubectl -n "$NS" rollout status deployment/canvas-service --timeout=180s >/dev/null 2>&1 \
    && [ "$(kubectl -n "$NS" get deployment canvas-service -o jsonpath='{.status.readyReplicas}')" -ge 3 ]; then
    pass "deleted pod is replaced and at least 3 replicas are ready again"
else
    fail "deleted pod is replaced and at least 3 replicas are ready again"
fi

echo
if [ "$failures" -eq 0 ]; then
    echo "All end to end checks passed"
else
    echo "${failures} check(s) failed"
    exit 1
fi
