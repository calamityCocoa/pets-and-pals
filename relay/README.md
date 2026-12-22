# Pets&Pals pet-sharing relay

A tiny Cloudflare Worker that lets players who turned on **Share my pet** see each other's pets
on any server. It runs on Cloudflare's free plan.

## What it stores and sees

- Your Minecraft name and UUID while you're connected (checked with Mojang, like an online-mode server does).
- A hash of the server address you're on, never the address itself.
- Your pet's species, skin, outfit and name, kept in memory only while you're connected.
- Pet-pack files (`.pet`) you share, stored by their SHA-256 for 30 days. They are data only and every
  player's mod opens them with the same safe reader it uses for the `pets` folder.

Nothing is logged, and no code ever goes through the relay.

## Deploy (once)

You need [Node.js](https://nodejs.org) 20 or newer and a free Cloudflare account.

```sh
cd relay
npm install
npx wrangler login     # opens your browser to allow access
npx wrangler deploy    # first time: pick a workers.dev subdomain when asked
```

The last line prints the relay's address, like `https://pets-and-pals-relay.<you>.workers.dev`.
That address goes into the mod's default relay setting.

To update it later, run `npx wrangler deploy` again.

## Test locally

```sh
npx wrangler dev -c test/wrangler.test.toml --port 8799 --local &
node test/run.mjs
```

The test entry answers Mojang's sign-in check itself, so it runs offline.

## Protocol

- `GET /room/<sha256 of server address>?user=<name>&sid=<random hex>` upgrades to a WebSocket after
  `hasJoined(user, sid)` succeeds. The mod calls Mojang's `joinServer` with the same `sid` first.
- Client → relay: `{"t":"pet","pet":{"species":"fox","skin":"snow","outfit":"straw_hat-bandana-red","name":"Fenny","pack":"<sha256>"}}`
  (at most two a second), a binary frame with a `.pet` file (at most 1 MB, one a minute), or `{"t":"ping"}`.
- Relay → client: `hello`, `pet` (`uuid`, `name`, `pet`), `gone` (`uuid`), `stored` (`hash`), `error`, `pong`.
- `GET /blob/<sha256>` returns a shared `.pet` file.
