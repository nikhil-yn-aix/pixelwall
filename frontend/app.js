const state = {
    size: 32,
    pixels: {},
    palette: [],
    color: null,
    hover: null,
    token: null,
    username: null,
};

const wall = document.getElementById("wall");
const ctx = wall.getContext("2d");
const loggedOutEl = document.getElementById("logged-out");
const loggedInEl = document.getElementById("logged-in");
const usernameInput = document.getElementById("username");
const passwordInput = document.getElementById("password");
const whoEl = document.getElementById("who");
const paletteEl = document.getElementById("palette");
const messageEl = document.getElementById("message");
const hoverEl = document.getElementById("hover");
const leadersEl = document.getElementById("leaders");
const podEl = document.getElementById("pod");
const statusEl = document.getElementById("status");

function readSession() {
    try {
        return JSON.parse(localStorage.getItem("pixelwall-session"));
    } catch (e) {
        return null;
    }
}

function writeSession(session) {
    try {
        if (session) {
            localStorage.setItem("pixelwall-session", JSON.stringify(session));
        } else {
            localStorage.removeItem("pixelwall-session");
        }
    } catch (e) {
        return;
    }
}

function setSession(session) {
    state.token = session ? session.token : null;
    state.username = session ? session.username : null;
    writeSession(session);
    loggedOutEl.hidden = !!session;
    loggedInEl.hidden = !session;
    whoEl.textContent = state.username || "";
}

async function call(path, options) {
    const response = await fetch(path, options);
    const pod = response.headers.get("X-Served-By");
    if (pod && path === "/api/canvas") {
        podEl.textContent = pod;
    }
    return response;
}

async function authenticate(path) {
    const body = JSON.stringify({ username: usernameInput.value.trim(), password: passwordInput.value });
    const response = await call(path, { method: "POST", headers: { "Content-Type": "application/json" }, body });
    const data = response.status === 201 ? {} : await response.json().catch(() => ({}));
    return { ok: response.ok, data };
}

async function login() {
    const { ok, data } = await authenticate("/auth/login");
    if (!ok) {
        showMessage(data.error || "Could not log in", "error");
        return false;
    }
    setSession({ token: data.token, username: data.username });
    passwordInput.value = "";
    showMessage("Logged in. Pick a cell.", "ok");
    return true;
}

async function register() {
    const { ok, data } = await authenticate("/auth/register");
    if (!ok) {
        showMessage(data.error || "Could not register", "error");
        return;
    }
    await login();
}

function showMessage(text, kind) {
    messageEl.textContent = text;
    messageEl.className = "message " + (kind || "");
}

function cellSize() {
    return wall.width / state.size;
}

function draw() {
    const cell = cellSize();
    ctx.fillStyle = "#ffffff";
    ctx.fillRect(0, 0, wall.width, wall.height);
    for (const [key, color] of Object.entries(state.pixels)) {
        const [x, y] = key.split(":").map(Number);
        ctx.fillStyle = color;
        ctx.fillRect(x * cell, y * cell, cell, cell);
    }
    ctx.strokeStyle = "rgba(0, 0, 0, 0.08)";
    ctx.lineWidth = 1;
    for (let i = 0; i <= state.size; i++) {
        ctx.beginPath();
        ctx.moveTo(i * cell, 0);
        ctx.lineTo(i * cell, wall.height);
        ctx.moveTo(0, i * cell);
        ctx.lineTo(wall.width, i * cell);
        ctx.stroke();
    }
    if (state.hover) {
        ctx.strokeStyle = "#4f8cff";
        ctx.lineWidth = 3;
        ctx.strokeRect(state.hover.x * cell + 1.5, state.hover.y * cell + 1.5, cell - 3, cell - 3);
    }
}

function buildPalette() {
    paletteEl.innerHTML = "";
    state.palette.forEach((color) => {
        const swatch = document.createElement("button");
        swatch.type = "button";
        swatch.className = "swatch" + (color === state.color ? " selected" : "");
        swatch.style.background = color;
        swatch.title = color;
        swatch.addEventListener("click", () => {
            state.color = color;
            buildPalette();
        });
        paletteEl.appendChild(swatch);
    });
}

async function loadCanvas() {
    try {
        const response = await call("/api/canvas");
        const data = await response.json();
        state.size = data.size;
        state.pixels = data.pixels;
        if (state.palette.length === 0) {
            state.palette = data.palette;
            state.color = data.palette[5];
            buildPalette();
        }
        statusEl.textContent = "";
        draw();
    } catch (e) {
        statusEl.textContent = "Can't reach the wall, retrying...";
    }
}

async function loadLeaders() {
    try {
        const response = await call("/api/leaderboard");
        if (!response.ok) {
            leadersEl.innerHTML = "";
            const item = document.createElement("li");
            item.textContent = "Leaderboard unavailable";
            item.className = "muted";
            leadersEl.appendChild(item);
            return;
        }
        const entries = await response.json();
        leadersEl.innerHTML = "";
        entries.forEach((entry) => {
            const item = document.createElement("li");
            item.textContent = entry.user;
            const count = document.createElement("span");
            count.textContent = entry.pixels;
            item.appendChild(count);
            leadersEl.appendChild(item);
        });
    } catch (e) {
        return;
    }
}

function cellFromEvent(event) {
    const rect = wall.getBoundingClientRect();
    const x = Math.floor(((event.clientX - rect.left) / rect.width) * state.size);
    const y = Math.floor(((event.clientY - rect.top) / rect.height) * state.size);
    return { x: Math.min(Math.max(x, 0), state.size - 1), y: Math.min(Math.max(y, 0), state.size - 1) };
}

function describeResult(cell, data) {
    let text = "Painted " + cell.x + ", " + cell.y;
    if (data.standing) {
        text += ". You are #" + data.standing.rank + " with " + data.standing.pixels + " pixels";
    }
    return text;
}

wall.addEventListener("mousemove", (event) => {
    state.hover = cellFromEvent(event);
    hoverEl.textContent = "Cell " + state.hover.x + ", " + state.hover.y;
    draw();
});

wall.addEventListener("mouseleave", () => {
    state.hover = null;
    hoverEl.textContent = "Hover a cell to see its position";
    draw();
});

wall.addEventListener("click", async (event) => {
    if (!state.token) {
        showMessage("Log in to paint", "error");
        return;
    }
    const cell = cellFromEvent(event);
    const body = { x: cell.x, y: cell.y, color: state.color };
    try {
        const response = await call("/api/pixel", {
            method: "POST",
            headers: { "Content-Type": "application/json", Authorization: "Bearer " + state.token },
            body: JSON.stringify(body),
        });
        if (response.status === 401) {
            setSession(null);
            showMessage("Your session expired, log in again", "error");
            return;
        }
        const data = await response.json();
        if (response.ok) {
            state.pixels[cell.x + ":" + cell.y] = state.color;
            showMessage(describeResult(cell, data), "ok");
            draw();
            setTimeout(loadLeaders, 500);
        } else {
            showMessage(data.error || "Something went wrong", "error");
        }
    } catch (e) {
        showMessage("Can't reach the wall right now", "error");
    }
});

loggedOutEl.addEventListener("submit", (event) => {
    event.preventDefault();
    login();
});
document.getElementById("register").addEventListener("click", register);
document.getElementById("logout").addEventListener("click", () => {
    setSession(null);
    showMessage("Logged out", "");
});

setSession(readSession());
loadCanvas();
loadLeaders();
setInterval(loadCanvas, 2000);
setInterval(loadLeaders, 4000);
