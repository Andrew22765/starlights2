const $ = (s) => document.querySelector(s);
const ACC = [['Violet', '#c4b5fd'], ['Blue', '#93c5fd'], ['Cyan', '#67e8f9'], ['Green', '#86efac'], ['Yellow', '#fde68a'],
             ['Orange', '#fdba74'], ['Pink', '#f9a8d4'], ['Red', '#fca5a5'], ['White', '#ffffff']];

const S = Object.assign({ version: null, ram: 4, accent: 0, nick: '', mod: true, minimize: true }, (() => {
  try { return JSON.parse(localStorage.getItem('starlight-launcher') || '{}'); } catch { return {}; }
})());
const save = () => { try { localStorage.setItem('starlight-launcher', JSON.stringify(S)); } catch {} };

// ---------- часы (как на экране блокировки)
function tick() {
  const d = new Date();
  $('#time').textContent = String(d.getHours()).padStart(2, '0') + ':' + String(d.getMinutes()).padStart(2, '0');
  let ds = d.toLocaleDateString('ru-RU', { weekday: 'long', day: 'numeric', month: 'long' });
  $('#date').textContent = ds[0].toUpperCase() + ds.slice(1);
}
tick(); setInterval(tick, 1000);

// ---------- звёзды
(function stars() {
  const c = $('#stars'), g = c.getContext('2d');
  const st = Array.from({ length: 70 }, (_, i) => ({ x: Math.random() * 1040, y: Math.random() * 640, p: Math.random() * 6.28, big: i % 7 === 0 }));
  function draw(t) {
    g.clearRect(0, 0, 1040, 640);
    for (const s of st) {
      const a = 0.15 + 0.55 * (0.5 + 0.5 * Math.sin(t / 700 + s.p));
      g.fillStyle = `rgba(255,255,255,${a})`;
      g.fillRect(Math.floor(s.x), Math.floor(s.y), 1, 1);
      if (s.big) { g.fillStyle = `rgba(217,200,255,${a / 2})`; g.fillRect(s.x - 1, s.y, 3, 1); g.fillRect(s.x, s.y - 1, 1, 3); }
    }
    setTimeout(() => requestAnimationFrame(draw), 60);
  }
  requestAnimationFrame(draw);
})();

// ---------- оформление
function applyAccent() {
  document.documentElement.style.setProperty('--accent', ACC[S.accent][1]);
  $('#acc-name').textContent = ACC[S.accent][0];
  document.querySelectorAll('#swatches button').forEach((b, i) => b.classList.toggle('on', i === S.accent));
}
ACC.forEach(([n, c], i) => {
  const b = document.createElement('button');
  b.style.background = c; b.title = n;
  b.onclick = () => { S.accent = i; save(); applyAccent(); };
  $('#swatches').appendChild(b);
});
applyAccent();

$('#ram').value = S.ram;
$('#ram-val').textContent = S.ram + ' ГБ';
$('#ram').oninput = (e) => { S.ram = Number(e.target.value); $('#ram-val').textContent = S.ram + ' ГБ'; save(); };

// ---------- ник и параметры (запоминаются)
$('#nick').value = S.nick;
$('#nick').oninput = (e) => { S.nick = e.target.value.replace(/[^A-Za-z0-9_]/g, ''); e.target.value = S.nick; save(); };
$('#opt-mod').checked = S.mod; $('#opt-mod').onchange = (e) => { S.mod = e.target.checked; save(); };
$('#opt-min').checked = S.minimize; $('#opt-min').onchange = (e) => { S.minimize = e.target.checked; save(); };

// ---------- окно
$('#btn-min').onclick = () => window.api.minimize();
$('#btn-close').onclick = () => window.api.close();
$('#b-quit').onclick = () => window.api.close();
$('#b-folder').onclick = () => S.version && window.api.openFolder(S.version);
$('#b-launch').onclick = async () => {
  setStatus('Ставлю сборку для официального Minecraft Launcher…'); $('.progress').classList.add('on');
  const r = await window.api.install({ version: S.version, ramGb: S.ram });
  if (!r.ok) { setStatus('Ошибка: ' + r.message, 'err'); return; }
  const l = await window.api.launch();
  setStatus(`Профиль «Starlight ${S.version}» создан${l.ok ? ', открываю Minecraft Launcher' : '. Откройте Minecraft Launcher и выберите его'}.`, 'ok');
  setTimeout(() => $('.progress').classList.remove('on'), 1500);
};
$('#b-console').onclick = () => { $('#console').hidden = !$('#console').hidden; };
$('#console-close').onclick = () => { $('#console').hidden = true; };
$('#b-stop').onclick = () => window.api.stop();

// ---------- версии и состояние
function setStatus(t, cls) { const s = $('#status'); s.textContent = t; s.className = 'status' + (cls ? ' ' + cls : ''); }

function mark(id, ok, okText) {
  const li = $(id); li.classList.toggle('ok', ok); li.querySelector('em').textContent = ok ? okText : 'не установлен';
}

async function refresh() {
  if (!S.version) return;
  const s = await window.api.status(S.version);
  mark('#p-fabric', s.fabric, 'установлен');
  mark('#p-api', s.api, 'установлен');
  mark('#p-mod', s.mod, 'установлен');
  $('#gamedir').textContent = s.gameDir;
}

async function initVersions() {
  const vs = await window.api.versions();
  const box = $('#versions');
  if (!vs.length) { setStatus('В этой сборке лаунчера нет мода. Соберите лаунчер через GitHub Actions.', 'err'); $('#play').disabled = true; return; }
  if (!vs.includes(S.version)) S.version = vs[0];
  vs.forEach((v) => {
    const b = document.createElement('button');
    b.textContent = 'Minecraft ' + v;
    b.onclick = () => { S.version = v; save(); box.querySelectorAll('button').forEach((x) => x.classList.toggle('on', x === b)); refresh(); };
    if (v === S.version) b.classList.add('on');
    box.appendChild(b);
  });
  refresh();
}
initVersions();

// ---------- запуск игры
let running = false;
function log(line) {
  const el = $('#log');
  el.textContent += line + '\n';
  if (el.textContent.length > 200000) el.textContent = el.textContent.slice(-150000);
  el.scrollTop = el.scrollHeight;
}
function setRunning(v) {
  running = v;
  $('#play').disabled = v;
  $('#play span').textContent = v ? 'Игра запущена' : 'Играть';
  $('#b-stop').disabled = !v;
}
setRunning(false);

window.api.onLog(log);
window.api.onProgress((p) => { $('#bar').style.width = p.percent + '%'; setStatus(p.text); });
window.api.onExit((code) => {
  setRunning(false);
  $('.progress').classList.remove('on');
  setStatus(code === 0 ? 'Игра закрыта' : `Игра закрылась с кодом ${code}. Подробности — в консоли.`, code === 0 ? '' : 'err');
  if (code !== 0) $('#console').hidden = false;
});

$('#play').onclick = async () => {
  if (!/^[A-Za-z0-9_]{3,16}$/.test(S.nick)) {
    setStatus('Ник: от 3 до 16 символов — латиница, цифры и _', 'err');
    $('#nick').focus();
    return;
  }
  setRunning(true);
  $('.progress').classList.add('on'); $('#bar').style.width = '0%';
  $('#log').textContent = '';
  setStatus('Начинаю…');
  const r = await window.api.play({ version: S.version, nick: S.nick, ramGb: S.ram, withMod: S.mod, minimize: S.minimize });
  if (!r.ok) {
    setRunning(false);
    $('.progress').classList.remove('on');
    setStatus('Ошибка: ' + r.message, 'err');
    log('ОШИБКА: ' + r.message);
  } else {
    setStatus('Игра запущена! Приятной игры.', 'ok');
    setTimeout(() => $('.progress').classList.remove('on'), 1500);
  }
  refresh();
};
