// Pets&Pals pet-sharing relay (Cloudflare Worker + Durable Objects).
//
// What it does: players who turned sharing on and are on the same Minecraft server join one
// "room" (named by a hash of the server address, so the relay never sees the address). Each
// player tells the room which pet they have out; the room tells everyone else. Pet-pack pets
// (.pet files) are stored by their SHA-256 so friends can download the same data.
//
// What it never does: run, inspect or send code. Messages are small JSON, files are opaque
// bytes with a size cap that the mod opens with its own data-only reader. Nothing is logged.
//
// Sign-in: the mod asks Mojang's session server to "join" a random server id, exactly as it
// does when joining an online-mode server, then sends that id here. We ask Mojang whether
// that player really joined it (hasJoined), so nobody can pretend to be someone else.

const MAX_MESSAGE = 4096;          // bytes of JSON per message
const MAX_BLOB = 1024 * 1024;      // a .pet file
const MAX_ROOM = 200;              // players per room
const BLOB_TTL = 60 * 60 * 24 * 30; // keep shared pets 30 days after the last upload
const HEX64 = /^[0-9a-f]{64}$/;
const NAME = /^[A-Za-z0-9_]{1,16}$/;
const SERVER_ID = /^[0-9a-f]{16,40}$/;

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const parts = url.pathname.split("/").filter(Boolean);

    if (parts.length === 0) return text("Pets&Pals relay. See github.com/calamityCocoa/pets-and-pals", 200);

    // GET /blob/<sha256>: a shared .pet file (data only; the mod checks the hash and reads it safely)
    if (parts[0] === "blob" && parts.length === 2 && request.method === "GET") {
      const hash = parts[1];
      if (!HEX64.test(hash)) return text("bad hash", 400);
      const data = await env.PET_BLOBS.get(hash, "arrayBuffer");
      if (!data) return text("not found", 404);
      return new Response(data, {
        headers: {
          "content-type": "application/octet-stream",
          "cache-control": "public, max-age=31536000, immutable",
          "x-content-type-options": "nosniff",
        },
      });
    }

    // GET /room/<sha256 of server address>?user=<name>&sid=<server id>  (WebSocket)
    if (parts[0] === "room" && parts.length === 2) {
      if (request.headers.get("upgrade") !== "websocket") return text("expected a websocket", 426);
      const room = parts[1];
      const user = url.searchParams.get("user") || "";
      const sid = url.searchParams.get("sid") || "";
      if (!HEX64.test(room) || !NAME.test(user) || !SERVER_ID.test(sid)) return text("bad request", 400);
      const profile = await verify(user, sid);
      if (!profile) return text("sign-in failed", 403);
      const id = env.ROOMS.idFromName(room);
      const headers = new Headers(request.headers);
      headers.set("x-pets-uuid", profile.id);
      headers.set("x-pets-name", profile.name);
      return env.ROOMS.get(id).fetch(new Request(request.url, { headers }));
    }

    return text("not found", 404);
  },
};

/** Asks Mojang whether {@code user} just joined {@code sid}. Returns {id, name} or null. */
async function verify(user, sid) {
  const url = "https://sessionserver.mojang.com/session/minecraft/hasJoined?username="
    + encodeURIComponent(user) + "&serverId=" + encodeURIComponent(sid);
  try {
    const response = await fetch(url, { headers: { "user-agent": "pets-and-pals-relay" } });
    if (response.status !== 200) return null;
    const profile = await response.json();
    if (typeof profile.id !== "string" || !/^[0-9a-f]{32}$/.test(profile.id)) return null;
    if (typeof profile.name !== "string" || !NAME.test(profile.name)) return null;
    return { id: profile.id, name: profile.name };
  } catch (e) {
    return null;
  }
}

function text(body, status) {
  return new Response(body, { status, headers: { "content-type": "text/plain" } });
}

/**
 * One room per Minecraft server. Uses the WebSocket Hibernation API, so an idle room costs
 * nothing. Each socket's attachment holds the player and their current pet.
 */
export class Room {
  constructor(state, env) {
    this.state = state;
    this.env = env;
  }

  async fetch(request) {
    const uuid = request.headers.get("x-pets-uuid");
    const name = request.headers.get("x-pets-name");
    if (!uuid || !name) return text("bad request", 400);
    const sockets = this.state.getWebSockets();
    if (sockets.length >= MAX_ROOM) return text("room full", 503);
    // one connection per player: a new one replaces the old
    for (const old of sockets) {
      const info = old.deserializeAttachment();
      if (info && info.uuid === uuid) {
        try { old.close(4000, "replaced"); } catch (e) { /* already closed */ }
      }
    }
    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);
    this.state.acceptWebSocket(server);
    server.serializeAttachment({ uuid, name, pet: null, lastMessage: 0, lastUpload: 0 });
    // tell the newcomer who it is and which pets are already out
    server.send(JSON.stringify({ t: "hello", uuid, name }));
    for (const other of this.state.getWebSockets()) {
      if (other === server) continue;
      const info = other.deserializeAttachment();
      if (info && info.pet && info.uuid !== uuid) server.send(JSON.stringify({ t: "pet", uuid: info.uuid, name: info.name, pet: info.pet }));
    }
    return new Response(null, { status: 101, webSocket: client });
  }

  async webSocketMessage(socket, message) {
    const info = socket.deserializeAttachment();
    if (!info) return socket.close(4001, "no session");
    const now = Date.now();

    if (typeof message !== "string") {
      // binary: a .pet file to share (at most one a minute, 1 MB)
      if (now - info.lastUpload < 60000) return send(socket, { t: "error", error: "slow down" });
      if (message.byteLength > MAX_BLOB) return send(socket, { t: "error", error: "too large" });
      info.lastUpload = now;
      socket.serializeAttachment(info);
      const hash = hex(await crypto.subtle.digest("SHA-256", message));
      const existing = await this.env.PET_BLOBS.get(hash, "arrayBuffer");
      if (!existing) await this.env.PET_BLOBS.put(hash, message, { expirationTtl: BLOB_TTL });
      return send(socket, { t: "stored", hash });
    }

    if (message.length > MAX_MESSAGE) return send(socket, { t: "error", error: "too large" });
    if (now - info.lastMessage < 500) return; // at most two updates a second
    info.lastMessage = now;
    socket.serializeAttachment(info);
    let data;
    try { data = JSON.parse(message); } catch (e) { return send(socket, { t: "error", error: "bad json" }); }
    if (!data || typeof data !== "object") return;

    if (data.t === "pet") {
      const pet = cleanPet(data.pet);
      info.pet = pet;
      socket.serializeAttachment(info);
      this.broadcast(socket, { t: "pet", uuid: info.uuid, name: info.name, pet });
    } else if (data.t === "ping") {
      send(socket, { t: "pong" });
    }
  }

  async webSocketClose(socket) {
    this.gone(socket);
  }

  async webSocketError(socket) {
    this.gone(socket);
  }

  gone(socket) {
    const info = socket.deserializeAttachment();
    if (info) this.broadcast(socket, { t: "gone", uuid: info.uuid });
  }

  broadcast(from, data) {
    const json = JSON.stringify(data);
    for (const socket of this.state.getWebSockets()) {
      if (socket !== from) {
        try { socket.send(json); } catch (e) { /* closing */ }
      }
    }
  }
}

/** Only these fields, only these shapes, get passed on. Anything else is dropped. */
function cleanPet(pet) {
  if (!pet || typeof pet !== "object") return null;
  const out = {};
  if (typeof pet.species === "string" && /^[a-z0-9_.:\/-]{1,96}$/.test(pet.species) && !pet.species.includes("..")) out.species = pet.species;
  else return null;
  if (typeof pet.skin === "string" && /^[a-z0-9_-]{1,32}$/.test(pet.skin)) out.skin = pet.skin;
  if (typeof pet.outfit === "string" && /^[a-z_-]{1,64}$/.test(pet.outfit)) out.outfit = pet.outfit;
  if (typeof pet.name === "string") out.name = pet.name.replace(/\u00a7./gs, "").replace(/[\u0000-\u001f\u007f\u00a7]/g, "").slice(0, 32);
  if (typeof pet.pack === "string" && HEX64.test(pet.pack)) out.pack = pet.pack;
  return out;
}

function send(socket, data) {
  try { socket.send(JSON.stringify(data)); } catch (e) { /* closing */ }
}

function hex(buffer) {
  return [...new Uint8Array(buffer)].map(b => b.toString(16).padStart(2, "0")).join("");
}
