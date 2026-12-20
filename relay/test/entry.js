// Test-only entry: answers Mojang's hasJoined locally so the room logic can be tried offline.
// Never deployed (wrangler.toml points at src/index.js).
import worker, { Room } from "../src/index.js";
const realFetch = globalThis.fetch;
globalThis.fetch = async (input, init) => {
  const url = new URL(typeof input === "string" ? input : input.url);
  if (url.hostname === "sessionserver.mojang.com") {
    const name = url.searchParams.get("username");
    if (url.searchParams.get("serverId") === "deadbeefdeadbeef") return new Response("", { status: 204 });
    const id = (name.toLowerCase() + "0".repeat(32)).replace(/[^0-9a-f]/g, "0").slice(0, 32);
    return Response.json({ id, name });
  }
  return realFetch(input, init);
};
export { Room };
export default worker;
