const STORAGE_ROOM = "wschat.room";
const STORAGE_AUTHOR = "wschat.author";
const GROUP_WINDOW_MS = 5 * 60 * 1000;

const state = {
  room: localStorage.getItem(STORAGE_ROOM) || "general",
  author: localStorage.getItem(STORAGE_AUTHOR) || "guest",
  socket: null,
  reconnectDelay: 1000,
  reconnectTimer: 0,
  historyLoaded: false,
  messages: new Map(),
};

const els = {
  messages: document.getElementById("messages"),
  list: document.getElementById("message-list"),
  composer: document.getElementById("composer"),
  text: document.getElementById("text"),
  send: document.getElementById("send"),
  author: document.getElementById("author"),
  roomTitle: document.getElementById("room-title"),
  status: document.querySelector(".status"),
  statusLabel: document.querySelector(".status__label"),
  rooms: [...document.querySelectorAll(".room")],
  toast: document.getElementById("toast"),
};

const timeFormat = new Intl.DateTimeFormat(undefined, { hour: "2-digit", minute: "2-digit" });
let toastTimer = 0;

function init() {
  els.author.value = state.author;
  els.list.replaceChildren(emptyState());

  els.author.addEventListener("input", onAuthorInput);
  els.author.addEventListener("change", rebuild);
  els.text.addEventListener("input", updateSendState);
  els.composer.addEventListener("submit", (event) => {
    event.preventDefault();
    send();
  });
  els.rooms.forEach((button) => {
    button.addEventListener("click", () => switchRoom(button.dataset.room));
  });

  selectRoomButton();
  updateRoomChrome();
  updateSendState();
  connect();
}

function updateRoomChrome() {
  if (els.roomTitle) els.roomTitle.textContent = state.room;
  els.text.placeholder = `Message #${state.room}`;
}

function onAuthorInput() {
  state.author = els.author.value.trim();
  localStorage.setItem(STORAGE_AUTHOR, state.author);
  updateSendState();
}

function selectRoomButton() {
  els.rooms.forEach((button) => {
    const active = button.dataset.room === state.room;
    button.classList.toggle("is-active", active);
    button.setAttribute("aria-selected", String(active));
  });
}

function connect() {
  clearTimeout(state.reconnectTimer);

  const previous = state.socket;
  state.socket = null;
  if (previous) {
    try {
      previous.close();
    } catch {
      // already closed
    }
  }

  setStatus("connecting");
  const socket = new WebSocket(wsUrl());
  state.socket = socket;
  updateSendState();

  socket.addEventListener("open", () => {
    if (state.socket !== socket) return;
    state.reconnectDelay = 1000;
    setStatus("online");
    updateSendState();
    loadHistory();
  });

  socket.addEventListener("message", (event) => {
    if (state.socket !== socket) return;
    handleMessage(event.data);
  });

  socket.addEventListener("close", () => {
    if (state.socket !== socket) return;
    setStatus("offline");
    updateSendState();
    scheduleReconnect();
  });

  socket.addEventListener("error", () => {
    if (state.socket !== socket) return;
    setStatus("offline");
  });
}

function scheduleReconnect() {
  clearTimeout(state.reconnectTimer);
  const delay = state.reconnectDelay;
  state.reconnectDelay = Math.min(delay * 2, 10000);
  state.reconnectTimer = setTimeout(connect, delay);
}

function wsUrl() {
  const base = new URL(".", document.baseURI);
  const scheme = base.protocol === "https:" ? "wss:" : "ws:";
  return `${scheme}//${base.host}${base.pathname}ws/chat/${encodeURIComponent(state.room)}`;
}

async function loadHistory() {
  const room = state.room;
  try {
    const url = new URL("api/messages", document.baseURI);
    url.searchParams.set("room", room);
    url.searchParams.set("limit", "50");
    const response = await fetch(url, { headers: { Accept: "application/json" } });
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    const history = await response.json();
    if (room !== state.room) return;
    for (const message of history) {
      state.messages.set(message.id, message);
    }
    state.historyLoaded = true;
    rebuild();
  } catch (error) {
    showToast(`Could not load history: ${error.message}`);
  }
}

function handleMessage(raw) {
  let payload;
  try {
    payload = JSON.parse(raw);
  } catch {
    return;
  }
  if (payload && typeof payload.error === "string") {
    showToast(payload.error);
    return;
  }
  if (!payload || typeof payload.id !== "number" || state.messages.has(payload.id)) {
    return;
  }
  state.messages.set(payload.id, payload);
  if (state.historyLoaded) {
    insertMessage(payload);
  }
}

function rebuild() {
  els.list.replaceChildren();
  const sorted = sortedMessages();
  if (sorted.length === 0) {
    els.list.append(emptyState());
  } else {
    let previous = null;
    for (const message of sorted) {
      els.list.append(renderMessage(message, previous));
      previous = message;
    }
  }
  scrollToBottom();
}

function insertMessage(message) {
  const stick = isNearBottom();
  const empty = els.list.querySelector(".empty");
  if (empty) empty.remove();

  const sorted = sortedMessages();
  const index = sorted.findIndex((item) => item.id === message.id);
  const previous = index > 0 ? sorted[index - 1] : null;
  const node = renderMessage(message, previous);
  node.classList.add("is-new");

  const next = [...els.list.querySelectorAll(".msg")].find(
    (item) => Number(item.dataset.id) > message.id,
  );
  if (next) {
    els.list.insertBefore(node, next);
  } else {
    els.list.append(node);
  }

  if (stick) scrollToBottom();
}

function renderMessage(message, previous) {
  const self = message.author === state.author;
  const cont = previous !== null && previous.author === message.author && withinGroup(previous, message);

  const row = document.createElement("article");
  row.className = "msg" + (self ? " msg--self" : "") + (cont ? " msg--cont" : "");
  row.dataset.id = String(message.id);

  const avatar = document.createElement("div");
  avatar.className = "avatar";
  avatar.setAttribute("aria-hidden", "true");
  if (!cont) {
    avatar.style.setProperty("--hue", String(hue(message.author)));
    avatar.textContent = initial(message.author);
  }
  row.append(avatar);

  const body = document.createElement("div");
  body.className = "msg__body";

  if (!cont) {
    const meta = document.createElement("div");
    meta.className = "msg__meta";
    if (!self) {
      const author = document.createElement("span");
      author.className = "msg__author";
      author.textContent = message.author;
      meta.append(author);
    }
    const time = document.createElement("time");
    time.className = "msg__time";
    time.dateTime = message.sentAt;
    time.textContent = formatTime(message.sentAt);
    meta.append(time);
    body.append(meta);
  }

  const bubble = document.createElement("div");
  bubble.className = "bubble";
  bubble.textContent = message.text;
  body.append(bubble);

  row.append(body);
  return row;
}

function sortedMessages() {
  return [...state.messages.values()].sort((a, b) => a.id - b.id);
}

function withinGroup(previous, message) {
  const before = new Date(previous.sentAt).getTime();
  const after = new Date(message.sentAt).getTime();
  return Number.isFinite(before) && Number.isFinite(after) && Math.abs(after - before) < GROUP_WINDOW_MS;
}

function formatTime(iso) {
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? "" : timeFormat.format(date);
}

function hue(name) {
  let value = 0;
  for (const char of name) {
    value = (value * 31 + char.codePointAt(0)) % 360;
  }
  return value;
}

function initial(name) {
  return [...name.trim()][0]?.toUpperCase() ?? "?";
}

function emptyState() {
  const box = document.createElement("div");
  box.className = "empty";
  const title = document.createElement("strong");
  title.textContent = `#${state.room}`;
  const hint = document.createElement("span");
  hint.textContent = "No messages yet. Say hello.";
  box.append(title, hint);
  return box;
}

function send() {
  const text = els.text.value.trim();
  const author = els.author.value.trim();
  if (!text) return;
  if (!author) {
    showToast("Enter a name first");
    els.author.focus();
    return;
  }
  if (!isOpen()) {
    showToast("Not connected");
    return;
  }
  state.socket.send(JSON.stringify({ author, text }));
  els.text.value = "";
  updateSendState();
  els.text.focus();
}

function switchRoom(room) {
  if (!room || room === state.room) return;
  state.room = room;
  localStorage.setItem(STORAGE_ROOM, room);
  selectRoomButton();
  updateRoomChrome();
  state.messages.clear();
  state.historyLoaded = false;
  els.list.replaceChildren(emptyState());
  connect();
}

function isOpen() {
  return state.socket !== null && state.socket.readyState === WebSocket.OPEN;
}

function updateSendState() {
  els.send.disabled = !isOpen() || els.text.value.trim() === "" || els.author.value.trim() === "";
}

function setStatus(status) {
  els.status.dataset.status = status;
  els.statusLabel.textContent = status;
}

function showToast(message) {
  els.toast.textContent = message;
  els.toast.classList.add("is-visible");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => els.toast.classList.remove("is-visible"), 4000);
}

function isNearBottom() {
  const el = els.messages;
  return el.scrollHeight - el.scrollTop - el.clientHeight < 120;
}

function scrollToBottom() {
  els.messages.scrollTop = els.messages.scrollHeight;
}

init();
