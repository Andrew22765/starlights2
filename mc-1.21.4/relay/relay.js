// Starlight Relay: пересылает подключения друзей в ваш мир. Замена Radmin/Hamachi.
// Запуск:  TOKEN=мой_секрет node relay.js
// Порты (TCP) на сервере: CONTROL_PORT (по умолчанию 25570) и диапазон PORT_MIN..PORT_MAX (25600..25650).
const net = require('net');
const CONTROL_PORT = +process.env.CONTROL_PORT || 25570;
const TOKEN = process.env.TOKEN || '';
const PORT_MIN = +process.env.PORT_MIN || 25600;
const PORT_MAX = +process.env.PORT_MAX || 25650;
if (!TOKEN) { console.error('Задайте TOKEN, например: TOKEN=секрет node relay.js'); process.exit(1); }

const sessions = new Map();   // port -> {sock, server, ids:Set}
const pending = new Map();    // id -> {sock, timer, session}
let nextId = 1;

function log(...a) { console.log(new Date().toISOString(), ...a); }

function freePort() {
  for (let p = PORT_MIN; p <= PORT_MAX; p++) if (!sessions.has(p)) return p;
  return -1;
}

function endSession(s) {
  if (s.dead) return;
  s.dead = true;
  sessions.delete(s.port);
  clearInterval(s.ping);
  try { s.server.close(); } catch {}
  for (const id of s.ids) {
    const p = pending.get(id);
    if (p) { clearTimeout(p.timer); p.sock.destroy(); pending.delete(id); }
  }
  log('сессия закрыта, порт', s.port);
}

function startHost(sock) {
  const port = freePort();
  if (port < 0) { sock.end('ERR нет свободных портов\n'); return; }
  const s = { sock, port, ids: new Set(), dead: false };
  s.server = net.createServer(friend => {
    friend.setNoDelay(true);
    friend.on('error', () => {});
    friend.pause();
    const id = nextId++;
    s.ids.add(id);
    const timer = setTimeout(() => { pending.delete(id); s.ids.delete(id); friend.destroy(); }, 10000);
    pending.set(id, { sock: friend, timer });
    friend.on('close', () => { clearTimeout(timer); pending.delete(id); s.ids.delete(id); });
    sock.write(`CONN ${id}\n`);
  });
  s.server.on('error', e => { log('ошибка порта', port, e.message); endSession(s); sock.destroy(); });
  s.server.listen(port, () => {
    sessions.set(port, s);
    sock.write(`OK ${port}\n`);
    log('хост подключён, публичный порт', port);
  });
  s.ping = setInterval(() => sock.write('PING\n'), 20000);
  sock.setKeepAlive(true, 15000);
  sock.on('close', () => endSession(s));
  sock.on('error', () => {});
}

function pair(sock, id, rest) {
  const p = pending.get(id);
  if (!p) { sock.destroy(); return; }
  clearTimeout(p.timer);
  pending.delete(id);
  const friend = p.sock;
  sock.on('error', () => friend.destroy());
  friend.on('error', () => sock.destroy());
  sock.on('close', () => friend.destroy());
  friend.on('close', () => sock.destroy());
  if (rest.length) friend.write(rest);
  sock.pipe(friend);
  friend.pipe(sock);
}

net.createServer(sock => {
  sock.setNoDelay(true);
  sock.on('error', () => {});
  const wait = setTimeout(() => sock.destroy(), 10000);
  let buf = Buffer.alloc(0);
  const onData = d => {
    buf = Buffer.concat([buf, d]);
    const i = buf.indexOf(10);
    if (i < 0) { if (buf.length > 512) sock.destroy(); return; }
    sock.removeListener('data', onData);
    clearTimeout(wait);
    const line = buf.slice(0, i).toString().trim();
    const rest = buf.slice(i + 1);
    if (line.startsWith('HOST ')) {
      if (line.slice(5) !== TOKEN) { sock.end('ERR неверный токен\n'); return; }
      startHost(sock);
    } else if (line.startsWith('DATA ')) {
      pair(sock, +line.slice(5), rest);
    } else sock.destroy();
  };
  sock.on('data', onData);
}).listen(CONTROL_PORT, () => log('Starlight Relay запущен, управляющий порт', CONTROL_PORT,
  'публичные порты', `${PORT_MIN}-${PORT_MAX}`));
