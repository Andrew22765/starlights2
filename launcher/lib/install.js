// Установка Fabric, Fabric API и мода Starlight в папку Minecraft + профиль для официального лаунчера.
const fs = require('fs');
const fsp = fs.promises;
const path = require('path');
const os = require('os');
const { spawn } = require('child_process');
const { Readable } = require('stream');
const { pipeline } = require('stream/promises');

const UA = 'StarlightLauncher/1.0';

function mcDir() {
  if (process.env.STARLIGHT_MCDIR) return process.env.STARLIGHT_MCDIR;      // для проверки
  if (process.platform === 'win32')
    return path.join(process.env.APPDATA || path.join(os.homedir(), 'AppData', 'Roaming'), '.minecraft');
  if (process.platform === 'darwin') return path.join(os.homedir(), 'Library', 'Application Support', 'minecraft');
  return path.join(os.homedir(), '.minecraft');
}

function bundledModsDir() {
  const res = process.resourcesPath ? path.join(process.resourcesPath, 'mods') : '';
  if (res && fs.existsSync(res)) return res;
  return path.join(__dirname, '..', 'mods');
}

function cmpVersion(a, b) {
  const pa = a.split('.').map(Number), pb = b.split('.').map(Number);
  for (let i = 0; i < Math.max(pa.length, pb.length); i++) {
    const d = (pb[i] || 0) - (pa[i] || 0);
    if (d) return d;
  }
  return 0;
}

/** Версии игры, для которых в лаунчер вложен мод (файлы starlight-<версия>.jar). */
function versions() {
  try {
    return fs.readdirSync(bundledModsDir())
      .map((f) => /^starlight-(.+)\.jar$/.exec(f))
      .filter(Boolean)
      .map((m) => m[1])
      .sort(cmpVersion);
  } catch {
    return [];
  }
}

function instanceDir(v) { return path.join(mcDir(), 'starlight-' + v); }
function modsDir(v) { return path.join(instanceDir(v), 'mods'); }

async function getJson(url) {
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!r.ok) throw new Error(`Не удалось получить данные с ${new URL(url).host} (HTTP ${r.status})`);
  return r.json();
}

async function download(url, dest, onPct) {
  const r = await fetch(url, { headers: { 'User-Agent': UA } });
  if (!r.ok || !r.body) throw new Error(`Не удалось скачать файл (HTTP ${r.status})`);
  const total = Number(r.headers.get('content-length')) || 0;
  let got = 0;
  const src = Readable.fromWeb(r.body);
  src.on('data', (c) => { got += c.length; if (total && onPct) onPct(Math.round((got / total) * 100)); });
  await fsp.mkdir(path.dirname(dest), { recursive: true });
  await pipeline(src, fs.createWriteStream(dest + '.part'));
  await fsp.rename(dest + '.part', dest);
}

async function installFabricProfile(v) {
  const loaders = await getJson(`https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(v)}`);
  if (!Array.isArray(loaders) || !loaders.length) throw new Error(`Fabric пока не поддерживает Minecraft ${v}`);
  const pick = loaders.find((l) => l.loader && l.loader.stable) || loaders[0];
  const lv = pick.loader.version;
  const prof = await getJson(
    `https://meta.fabricmc.net/v2/versions/loader/${encodeURIComponent(v)}/${encodeURIComponent(lv)}/profile/json`);
  const id = prof.id;
  const dir = path.join(mcDir(), 'versions', id);
  await fsp.mkdir(dir, { recursive: true });
  await fsp.writeFile(path.join(dir, id + '.json'), JSON.stringify(prof, null, 2));
  return { id, loader: lv };
}

async function installFabricApi(v, onPct) {
  const q = `https://api.modrinth.com/v2/project/fabric-api/version?loaders=${encodeURIComponent('["fabric"]')}` +
            `&game_versions=${encodeURIComponent(JSON.stringify([v]))}`;
  const list = await getJson(q);
  if (!Array.isArray(list) || !list.length) throw new Error(`Не нашёл Fabric API для Minecraft ${v}`);
  const file = list[0].files.find((f) => f.primary) || list[0].files[0];
  const dir = modsDir(v);
  await fsp.mkdir(dir, { recursive: true });
  for (const f of await fsp.readdir(dir)) {
    if (/^fabric-api.*\.jar$/i.test(f) && f !== file.filename) await fsp.rm(path.join(dir, f));
  }
  const dest = path.join(dir, file.filename);
  if (!fs.existsSync(dest)) await download(file.url, dest, onPct);
  return file.filename;
}

async function installMod(v) {
  const src = path.join(bundledModsDir(), `starlight-${v}.jar`);
  if (!fs.existsSync(src)) throw new Error(`В лаунчер не вложен мод для Minecraft ${v}`);
  const dir = modsDir(v);
  await fsp.mkdir(dir, { recursive: true });
  for (const f of await fsp.readdir(dir)) {
    if (/^starlight.*\.jar$/i.test(f)) await fsp.rm(path.join(dir, f));
  }
  await fsp.copyFile(src, path.join(dir, 'starlight.jar'));
}

async function writeProfile(v, versionId, ramGb) {
  const file = path.join(mcDir(), 'launcher_profiles.json');
  let data = { profiles: {}, settings: {}, version: 3 };
  if (fs.existsSync(file)) {
    try {
      data = JSON.parse(await fsp.readFile(file, 'utf8'));
    } catch {
      await fsp.copyFile(file, file + '.starlight-backup');        // файл повреждён — сохраняем копию
    }
  }
  data.profiles = data.profiles || {};
  const key = 'starlight-' + v;
  const now = new Date().toISOString();
  const old = data.profiles[key] || {};
  data.profiles[key] = {
    ...old,
    name: `Starlight ${v}`,
    type: 'custom',
    created: old.created || now,
    lastUsed: now,
    icon: 'Grass',
    lastVersionId: versionId,
    gameDir: instanceDir(v),
    javaArgs: `-Xmx${ramGb}G -XX:+UseG1GC -XX:MaxGCPauseMillis=50`
  };
  await fsp.mkdir(path.dirname(file), { recursive: true });
  await fsp.writeFile(file, JSON.stringify(data, null, 2));
}

/** Полная установка. progress({percent, text}) вызывается по ходу дела. */
async function installAll({ version, ramGb }, progress) {
  const p = (percent, text) => progress && progress({ percent, text });
  const ram = Math.max(2, Math.min(32, Number(ramGb) || 4));
  if (!versions().includes(version)) throw new Error('Эта версия не поддерживается');

  p(5, 'Подключаю Fabric…');
  const fabric = await installFabricProfile(version);
  p(25, `Fabric Loader ${fabric.loader} установлен`);

  p(30, 'Скачиваю Fabric API…');
  const apiFile = await installFabricApi(version, (x) => p(30 + Math.round(x * 0.45), `Fabric API: ${x}%`));
  p(78, `Fabric API готов (${apiFile})`);

  p(85, 'Устанавливаю Starlight…');
  await installMod(version);

  p(93, 'Создаю профиль для Minecraft Launcher…');
  await writeProfile(version, fabric.id, ram);

  p(100, 'Готово!');
  return { ok: true, versionId: fabric.id, loader: fabric.loader, api: apiFile };
}

function status(v) {
  const dir = modsDir(v);
  const has = (re) => { try { return fs.readdirSync(dir).some((f) => re.test(f)); } catch { return false; } };
  let fabric = false;
  try {
    fabric = fs.readdirSync(path.join(mcDir(), 'versions')).some((d) => d.startsWith('fabric-loader-') && d.endsWith('-' + v));
  } catch {}
  return { mcDir: mcDir(), gameDir: instanceDir(v), fabric, api: has(/^fabric-api.*\.jar$/i), mod: has(/^starlight.*\.jar$/i) };
}

/** Открывает официальный Minecraft Launcher (вход в аккаунт остаётся там). */
function launchOfficial() {
  const cands = [];
  if (process.platform === 'win32') {
    const pf86 = process.env['ProgramFiles(x86)'], pf = process.env.ProgramFiles, la = process.env.LOCALAPPDATA;
    if (pf86) cands.push(path.join(pf86, 'Minecraft Launcher', 'MinecraftLauncher.exe'));
    if (pf) cands.push(path.join(pf, 'Minecraft Launcher', 'MinecraftLauncher.exe'));
    if (la) cands.push(path.join(la, 'Programs', 'Minecraft Launcher', 'MinecraftLauncher.exe'));
  } else if (process.platform === 'darwin') {
    cands.push('/Applications/Minecraft.app/Contents/MacOS/launcher');
  } else {
    cands.push('/usr/bin/minecraft-launcher', '/opt/minecraft-launcher/minecraft-launcher');
  }
  for (const c of cands) {
    if (fs.existsSync(c)) {
      try {
        spawn(c, [], { detached: true, stdio: 'ignore' }).unref();
        return { ok: true };
      } catch {}
    }
  }
  return { ok: false };
}

module.exports = { versions, status, installAll, launchOfficial, instanceDir, mcDir, bundledModsDir };
