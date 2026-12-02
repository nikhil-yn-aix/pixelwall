import http from "k6/http";
import { check } from "k6";

const BASE = __ENV.TARGET || "http://localhost:8080";
const USERS = 20;
const PALETTE = ["#E50000", "#E59500", "#E5D900", "#02BE01", "#00D3DD", "#0083C7", "#0000EA", "#820080"];
const JSON_HEADERS = { "Content-Type": "application/json" };

http.setResponseCallback(http.expectedStatuses(200, 201, 429));

export const options = {
    stages: [
        { duration: "20s", target: 30 },
        { duration: "60s", target: 80 },
        { duration: "10s", target: 0 },
    ],
    thresholds: {
        http_req_failed: ["rate<0.01"],
        http_req_duration: ["p(95)<1500"],
    },
};

export function setup() {
    const run = String(Date.now()).slice(-5);
    const tokens = [];
    for (let i = 0; i < USERS; i++) {
        const credentials = JSON.stringify({ username: "lt" + run + "x" + i, password: "loadtest1" });
        http.post(BASE + "/auth/register", credentials, { headers: JSON_HEADERS });
        const login = http.post(BASE + "/auth/login", credentials, { headers: JSON_HEADERS });
        tokens.push(login.json("token"));
    }
    return { tokens };
}

export default function (data) {
    const roll = Math.random();
    if (roll < 0.75) {
        const res = http.get(BASE + "/api/canvas");
        check(res, { "canvas 200": (r) => r.status === 200 });
    } else if (roll < 0.85) {
        const res = http.get(BASE + "/api/leaderboard");
        check(res, { "leaderboard 200": (r) => r.status === 200 });
    } else {
        const body = JSON.stringify({
            x: Math.floor(Math.random() * 32),
            y: Math.floor(Math.random() * 32),
            color: PALETTE[Math.floor(Math.random() * PALETTE.length)],
        });
        const res = http.post(BASE + "/api/pixel", body, {
            headers: { ...JSON_HEADERS, Authorization: "Bearer " + data.tokens[__VU % USERS] },
        });
        check(res, { "paint accepted or rate limited": (r) => r.status === 200 || r.status === 429 });
    }
}
