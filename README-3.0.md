# ZaquiMessenger 3.0

Everything wraps around the existing server. `server/server.js` is
**never touched** (TURN credentials stay safe).

## Files
- `phase3.js` — 3.0 server wrapper (own tables, `/api/v3/*`)
- `server.js` — entry point, now attaches phase2 + phase3
- `ui/index.html` + `public/index.html` — UI with the 3.0 script injected
  (source snippet: `ui/phase3-ui.html`)
- `smoke-test-3.js` — local test, 27 checks, pg-mem fake Postgres

## Install
1. Push these files to both repos (server repo + apps repo).
2. EthioDeploy redeploys from the server repo root — `node server.js`
   picks up phase3 automatically, tables auto-create.
3. Optional full ZAI brain: in EthioDeploy env vars add
   `ZAI_API_KEY` = your Gemini API key (paste it yourself, never in chat).
   Without it ZAI runs the built-in local brain (math, jokes, help,
   smart replies, translate).

## Features
- 👥 Group chats (contacts only, typing indicator, 3s polling)
- 🤖 ZAI — ZaquiAI chat contact + smart replies + 🌐 EN/ES translate on messages
- ⭕ Round video messages (30s cap)
- 📊 Polls, 🎞️ GIF picker (Openverse, free/no key), 📍 location sharing
- ✏️ Edit, 🗑️ delete-for-everyone, 📌 pin (pin bar), ↩️ reply/quote
- ⏰ Scheduled messages, 💨 disappearing messages (1h/24h/7d)
- 🎨 Glitch-core themes (glitch, neon-blue, neon-red, matrix, sunset, mono)
- 📁 Chat folders, 🟢 online + last seen, ✓✓ read-receipts toggle
- 🔊 Voice note speed (1x/1.5x/2x/0.5x)

## Later (native limits)
Screen share, call recording, custom ringtones per contact.

## Known limits
- Group/ZAI updates poll every ~3s (socket map lives in server.js).
- Read-receipt toggle hides your ticks from the other side; history
  loading still marks messages read server-side.
- Scheduled messages appear on next history load after they send.
