// Прямой запуск игры (как у TLauncher): скачивает файлы Mojang, ставит Fabric + Fabric API + Starlight,
// находит/ставит Java и запускает Minecraft с ником (офлайн-режим: одиночная игра, LAN и серверы без онлайн-проверки).
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const os = require('os');
const crypto = require('crypto');
const { spawn, spawnSync } = require('child_process');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const UA = 'StarlightLauncher/1.1';
const MANIFEST = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const ASSET_BASE = 'https://resources.download.minecraft.net/';
const LAUNCHER_VERSION = '1.1.0';

// ------------------------------------------------------------------ правила Mojang
function osName() { return process.platform === 'win32' ? 'windows' : process.platform === 'darwin' ? 'osx' : 'linux'; }

function ruleMatches(rule) {
  if (rule.features) for (const v of Object.values(rule.features)) if (v) return false;   // демо, своё разрешение… — не включаем
  if (rule.os) {
    if (rule.os.name && rule.os.name !== osName()) return false;
    if (rule.os.arch === 'x86' && process.arch !== 'ia32') return false;
  }
  return true;
}

function allowed(rules) {
  if (!rules || !rules.length) return true;
  let ok = false;
  for (const r of rules) if (ruleMatches(r)) ok = r.action === 'allow';
  return ok;
}

// ------------------------------------------------------------------ библиотеки
function libPath(lib) {
  if (lib.downloads && lib.downloads.artifact && lib.downloads.artifact.path) return lib.downloads.artifact.path;
  const [g, a, v, c] = lib.name.split(':');
  return `${g.replace(/\./g, '/')}/${a}/${v}/${a}-${v}${c ? '-' + c : ''}.jar`;
}

function libUrl(lib) {
  if (lib.downloads && lib.downloads.artifact && lib.downloads.artifact.url) return lib.downloads.artifact.url;
  const base = lib.url || 'https://libraries.minecraft.net/';
  return base.replace(/\/?$/, '/') + libPath(lib);
}

function libKey(lib) {
  const [g, a, , c] = lib.name.split(':');
  return `${g}:${a}:${c || ''}`;
}

/** Склеивает профиль Fabric (inheritsFrom) с ванильным json. Библиотеки Fabric заменяют одноимённые. */
function mergeVersion(parent, child) {
  const libs = new Map();
  for (const l of parent.libraries || []) libs.set(libKey(l), l);
  for (const l of child.libraries || []) libs.set(libKey(l), l);
  const pa = parent.arguments || {}, ca = child.arguments || {};
  return {
    ...parent,
    ...child,
    id: child.id,
    mainClass: child.mainClass || parent.mainClass,
    libraries: [...libs.values()],
    arguments: { jvm: [...(pa.jvm || []), ...(ca.jvm || [])], game: [...(pa.game || []), ...(ca.game || [])] },
    assetIndex: parent.assetIndex,
    assets: parent.assets,
    downloads: parent.downloads,
    javaVersion: child.javaVersion || parent.javaVersion
  };
}

// ------------------------------------------------------------------ аргументы запуска
function expandArgs(list, vars) {
  const out = [];
  const sub = (s) => s.replace(/\$\{([^}]+)\}/g, (_m, k) => (k in vars ? String(vars[k]) : ''));
  for (const a of list || []) {
    if (typeof a === 'string') { out.push(sub(a)); continue; }
    if (!allowed(a.rules)) continue;
    const v = a.value;
    for (const x of Array.isArray(v) ? v : [v]) out.push(sub(x));
  }
  return out;
}

function offlineUuid(name) {
  const h = crypto.createHash('md5').update('OfflinePlayer:' + name).digest();
  h[6] = (h[6] & 0x0f) | 0x30;
  h[8] = (h[8] & 0x3f) | 0x80;
  const x = h.toString('hex');
  return `${x.slice(0, 8)}-${x.slice(8, 12)}-${x.slice(12, 16)}-${x.slice(16, 20)}-${x.slice(20)}`;
}

function buildCommand(merged, ctx) {
  // ctx: { root, gameDir, nick, ramGb, javaBin }
  const libDir = path.join(ctx.root, 'libraries');
  const clientJar = path.join(ctx.root, 'versions', ctx.baseId, ctx.baseId + '.jar');
  const cp = [];
  for (const l of merged.libraries) {
    if (!allowed(l.rules)) continue;
    if (l.natives) continue;                                    // старые natives (до 1.19) не поддерживаются
    cp.push(path.join(libDir, ...libPath(l).split('/')));
  }
  cp.push(clientJar);
  const natives = path.join(ctx.root, 'versions', merged.id, 'natives');
  const vars = {
    auth_player_name: ctx.nick,
    version_name: merged.id,
    game_directory: ctx.gameDir,
    assets_root: path.join(ctx.root, 'assets'),
    assets_index_name: merged.assets || (merged.assetIndex && merged.assetIndex.id),
    auth_uuid: offlineUuid(ctx.nick),
    auth_access_token: '0',
    clientid: '0',
    auth_xuid: '0',
    user_type: 'legacy',
    version_type: merged.type || 'release',
    natives_directory: natives,
    launcher_name: 'StarlightLauncher',
    launcher_version: LAUNCHER_VERSION,
    classpath: cp.join(path.delimiter),
    library_directory: libDir,
    classpath_separator: path.delimiter,
    user_properties: '{}'
  };
  let jvm = expandArgs(merged.arguments.jvm, vars);
  if (!jvm.some((a) => a === '-cp' || a === '-classpath')) jvm = [...jvm, '-cp', vars.classpath];
  if (!jvm.some((a) => a.startsWith('-Djava.library.path'))) jvm.push('-Djava.library.path=' + natives);
  const game = expandArgs(merged.arguments.game, vars);
  const mem = [`-Xmx${ctx.ramGb}G`, '-XX:+UseG1GC', '-XX:MaxGCPauseMillis=50'];
  return { bin: ctx.javaBin, args: [...mem, ...jvm, merged.mainClass, ...game], cwd: ctx.gameDir, natives, classpath: cp };
}

// ------------------------------------------------------------------ скачивание
async function getJson(url) {
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!r.ok) throw new Error(`Не удалось получить данные с ${new URL(url).host} (HTTP ${r.status})`);
  return r.json();
}

async function fileOk(dest, size) {
  try { const st = await fsp.stat(dest); return !size || st.size === size; } catch { return false; }
}

async function fetchFile(url, dest, { sha1, size } = {}) {
  if (await fileOk(dest, size)) return false;
  let lastErr;
  for (let attempt = 1; attempt <= 3; attempt++) {
    try {
      const r = await fetch(url, { headers: { 'User-Agent': UA } });
      if (!r.ok || !r.body) throw new Error(`HTTP ${r.status}`);
      await fsp.mkdir(path.dirname(dest), { recursive: true });
      const hash = crypto.createHash('sha1');
      const src = Readable.fromWeb(r.body);
      src.on('data', (c) => hash.update(c));
      await pipeline(src, fs.createWriteStream(dest + '.part'));
      if (sha1 && hash.digest('hex') !== sha1) throw new Error('не совпала контрольная сумма');
      await fsp.rename(dest + '.part', dest);
      return true;
    } catch (e) {
      lastErr = e;
      await fsp.rm(dest + '.part', { force: true });
    }
  }
  throw new Error(`Не скачался ${path.basename(dest)}: ${lastErr && lastErr.message}`);
}

async function pool(list, n, fn) {
  let i = 0;
  await Promise.all(Array.from({ length: Math.min(n, list.length) }, async () => {
    while (i < list.length) { const k = i++; await fn(list[k], k); }
  }));
}

// ------------------------------------------------------------------ Java
function javaMajor(bin) {
  try {
    const r = spawnSync(bin, ['-version'], { encoding: 'utf8', timeout: 10000, windowsHide: true });
    const m = /version "(\d+)(?:\.(\d+))?/.exec((r.stderr || '') + (r.stdout || ''));
    if (!m) return 0;
    return m[1] === '1' ? Number(m[2]) : Number(m[1]);
  } catch { return 0; }
}

function walkFind(root, name, depth = 6) {
  try {
    for (const e of fs.readdirSync(root, { withFileTypes: true })) {
      const p = path.join(root, e.name);
      if (e.isFile() && e.name === name && path.basename(path.dirname(p)) === 'bin') return p;
      if (e.isDirectory() && depth > 0) { const r = walkFind(p, name, depth - 1); if (r) return r; }
    }
  } catch {}
  return null;
}

function findJava(major, extraRoots) {
  const exe = process.platform === 'win32' ? 'java.exe' : 'java';
  const cands = [];
  for (const r of extraRoots) { const f = fs.existsSync(r) && walkFind(r, exe); if (f) cands.push(f); }
  if (process.env.JAVA_HOME) cands.push(path.join(process.env.JAVA_HOME, 'bin', exe));
  cands.push('java');
  for (const c of cands) if ((c === 'java' || fs.existsSync(c)) && javaMajor(c) >= major) return c;
  return null;
}

async function ensureJava(major, root, officialMc, log, progress) {
  const own = path.join(root, 'runtime');
  const found = findJava(major, [own, path.join(officialMc || '', 'runtime')]);
  if (found) return found;
  if (process.platform !== 'win32') throw new Error(`Нужна Java ${major}. Установите её и запустите лаунчер снова.`);
  log(`Java ${major} не найдена — скачиваю…`);
  const url = `https://api.adoptium.net/v3/binary/latest/${major}/ga/windows/x64/jre/hotspot/normal/eclipse`;
  const zip = path.join(own, `jre-${major}.zip`);
  await fsp.mkdir(own, { recursive: true });
  const r = await fetch(url, { headers: { 'User-Agent': UA }, redirect: 'follow' });
  if (!r.ok || !r.body) throw new Error(`Не удалось скачать Java (HTTP ${r.status})`);
  const total = Number(r.headers.get('content-length')) || 0;
  let got = 0;
  const src = Readable.fromWeb(r.body);
  src.on('data', (c) => { got += c.length; if (total) progress(Math.round((got / total) * 100)); });
  await pipeline(src, fs.createWriteStream(zip));
  log('Распаковываю Java…');
  const AdmZip = require('adm-zip');
  new AdmZip(zip).extractAllTo(path.join(own, `jre-${major}`), true);
  await fsp.rm(zip, { force: true });
  const j = findJava(major, [own]);
  if (!j) throw new Error('Java скачана, но не найдена после распаковки');
  return j;
}

// ------------------------------------------------------------------ Fabric API и мод
async function installMods(version, modsDir, bundledDir, log) {
  await fsp.mkdir(modsDir, { recursive: true });
  const q = `https://api.modrinth.com/v2/project/fabric-api/version?loaders=${encodeURIComponent('["fabric"]')}` +
            `&game_versions=${encodeURIComponent(JSON.stringify([version]))}`;
  const list = await getJson(q);
  if (!Array.isArray(list) || !list.length) throw new Error(`Не нашёл Fabric API для Minecraft ${version}`);
  const file = list[0].files.find((f) => f.primary) || list[0].files[0];
  for (const f of await fsp.readdir(modsDir)) {
    if ((/^fabric-api.*\.jar$/i.test(f) && f !== file.filename) || /^starlight.*\.jar$/i.test(f)) await fsp.rm(path.join(modsDir, f));
  }
  if (await fetchFile(file.url, path.join(modsDir, file.filename), { sha1: file.hashes && file.hashes.sha1, size: file.size })) log('Fabric API: ' + file.filename);
  const src = path.join(bundledDir, `starlight-${version}.jar`);
  if (!fs.existsSync(src)) throw new Error(`В лаунчер не вложен мод для Minecraft ${version}`);
  await fsp.copyFile(src, path.join(modsDir, 'starlight.jar'));
}

// ------------------------------------------------------------------ подготовка и запуск
async function prepare(opts, io) {
  const { version, root, withMod, bundledDir, officialMc } = opts;
  const { log, progress } = io;
  const step = (p, t) => { progress({ percent: p, text: t }); log(t); };

  step(2, 'Загружаю список версий Minecraft…');
  const manifest = await getJson(MANIFEST);
  const entry = (manifest.versions || []).find((v) => v.id === version);
  if (!entry) throw new Error(`Версия ${version} не найдена у Mojang`);

  const vdir = path.join(root, 'versions', version);
  const vjson = path.join(vdir, version + '.json');
  await fsp.mkdir(vdir, { recursive: true });
  await fetchFile(entry.url, vjson, { sha1: entry.sha1 });
  const vanilla = JSON.parse(await fsp.readFile(vjson, 'utf8'));

  step(5, 'Подключаю Fabric…');
  const loaders = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(version)}`);
  if (!Array.isArray(loaders) || !loaders.length) throw new Error(`Fabric пока не поддерживает Minecraft ${version}`);
  const lv = (loaders.find((l) => l.loader && l.loader.stable) || loaders[0]).loader.version;
  const fprof = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(version)}/${encodeURIComponent(lv)}/profile/json`);
  await fsp.mkdir(path.join(root, 'versions', fprof.id), { recursive: true });
  await fsp.writeFile(path.join(root, 'versions', fprof.id, fprof.id + '.json'), JSON.stringify(fprof, null, 2));
  const merged = mergeVersion(vanilla, fprof);

  const major = (merged.javaVersion && merged.javaVersion.majorVersion) || 21;
  step(8, `Проверяю Java ${major}…`);
  const javaBin = await ensureJava(major, root, officialMc, log, (x) => progress({ percent: 8 + Math.round(x * 0.12), text: `Скачиваю Java ${major}: ${x}%` }));

  // client + libraries
  step(22, 'Скачиваю игру и библиотеки…');
  const tasks = [];
  const cl = vanilla.downloads && vanilla.downloads.client;
  if (!cl) throw new Error('У версии нет клиента для скачивания');
  tasks.push({ url: cl.url, dest: path.join(vdir, version + '.jar'), sha1: cl.sha1, size: cl.size });
  for (const l of merged.libraries) {
    if (!allowed(l.rules) || l.natives) continue;
    const a = l.downloads && l.downloads.artifact;
    tasks.push({ url: libUrl(l), dest: path.join(root, 'libraries', ...libPath(l).split('/')), sha1: a && a.sha1, size: a && a.size });
  }
  let done = 0;
  await pool(tasks, 8, async (t) => {
    await fetchFile(t.url, t.dest, t);
    done++;
    if (done % 5 === 0 || done === tasks.length) progress({ percent: 22 + Math.round((done / tasks.length) * 20), text: `Библиотеки: ${done}/${tasks.length}` });
  });

  // assets
  step(44, 'Скачиваю звуки и текстуры…');
  const ai = merged.assetIndex;
  const idxPath = path.join(root, 'assets', 'indexes', ai.id + '.json');
  await fetchFile(ai.url, idxPath, { sha1: ai.sha1, size: ai.size });
  const index = JSON.parse(await fsp.readFile(idxPath, 'utf8'));
  const objs = Object.values(index.objects || {});
  const uniq = [...new Map(objs.map((o) => [o.hash, o])).values()];
  let adone = 0;
  await pool(uniq, 16, async (o) => {
    const sub = o.hash.slice(0, 2);
    await fetchFile(`${ASSET_BASE}${sub}/${o.hash}`, path.join(root, 'assets', 'objects', sub, o.hash), { sha1: o.hash, size: o.size });
    adone++;
    if (adone % 40 === 0 || adone === uniq.length) progress({ percent: 44 + Math.round((adone / uniq.length) * 42), text: `Ресурсы: ${adone}/${uniq.length}` });
  });

  const gameDir = path.join(root, 'instances', version);
  await fsp.mkdir(gameDir, { recursive: true });
  await fsp.mkdir(path.join(root, 'versions', merged.id, 'natives'), { recursive: true });
  if (withMod) {
    step(88, 'Ставлю Fabric API и Starlight…');
    await installMods(version, path.join(gameDir, 'mods'), bundledDir, log);
  } else {
    step(88, 'Запускаю без модов…');
  }
  return { merged, javaBin, gameDir, baseId: version };
}

/** Подготавливает файлы и запускает игру. Возвращает дочерний процесс. */
async function play(opts, io) {
  const nick = String(opts.nick || '').trim();
  if (!/^[A-Za-z0-9_]{3,16}$/.test(nick)) throw new Error('Ник: от 3 до 16 символов — латиница, цифры и _');
  const ramGb = Math.max(2, Math.min(32, Number(opts.ramGb) || 4));
  const p = await prepare(opts, io);
  const cmd = buildCommand(p.merged, { root: opts.root, gameDir: p.gameDir, nick, ramGb, javaBin: p.javaBin, baseId: p.baseId });
  io.progress({ percent: 96, text: 'Запускаю Minecraft…' });
  io.log('> ' + cmd.bin + ' ' + cmd.args.map((a) => (a.length > 120 ? a.slice(0, 117) + '…' : a)).join(' '));
  const child = spawn(cmd.bin, cmd.args, { cwd: cmd.cwd, windowsHide: true });
  child.stdout.on('data', (d) => io.log(String(d).trimEnd()));
  child.stderr.on('data', (d) => io.log(String(d).trimEnd()));
  child.on('error', (e) => io.log('Ошибка запуска: ' + e.message));
  child.on('exit', (code) => io.onExit(code));
  io.progress({ percent: 100, text: 'Игра запущена!' });
  return child;
}

/** Что уже установлено для версии (для карточки «Сборка»). */
function status(root, version) {
  const gameDir = path.join(root, 'instances', version);
  const has = (dir, re) => { try { return fs.readdirSync(dir).some((f) => re.test(f)); } catch { return false; } };
  return {
    gameDir,
    fabric: has(path.join(root, 'versions'), new RegExp('^fabric-loader-.*-' + version.replace(/\./g, '\\.') + '$')),
    api: has(path.join(gameDir, 'mods'), /^fabric-api.*\.jar$/i),
    mod: has(path.join(gameDir, 'mods'), /^starlight.*\.jar$/i)
  };
}

module.exports = { status, play, prepare, buildCommand, mergeVersion, offlineUuid, allowed, expandArgs, libPath, libUrl, findJava, javaMajor };
