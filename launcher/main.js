const { app, BrowserWindow, ipcMain, shell } = require('electron');
const path = require('path');
const install = require('./lib/install');
const game = require('./lib/game');

let child = null;

let win;

function createWindow() {
  win = new BrowserWindow({
    width: 1040,
    height: 640,
    frame: false,
    resizable: false,
    backgroundColor: '#0b0b1e',
    title: 'Starlight Launcher',
    icon: path.join(__dirname, 'build', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });
  win.setMenu(null);
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));

  // режим проверки: сохранить скриншот окна и выйти (STARLIGHT_SHOT=путь.png)
  if (process.env.STARLIGHT_SHOT) {
    win.webContents.once('did-finish-load', () => {
      setTimeout(async () => {
        if (process.env.STARLIGHT_JS) { await win.webContents.executeJavaScript(process.env.STARLIGHT_JS); await new Promise((r) => setTimeout(r, 700)); }
        const img = await win.webContents.capturePage();
        require('fs').writeFileSync(process.env.STARLIGHT_SHOT, img.toPNG());
        app.quit();
      }, 1500);
    });
  }
}

app.whenReady().then(() => {
  createWindow();
  app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});

app.on('window-all-closed', () => { if (child) child.kill(); app.quit(); });

ipcMain.handle('versions', () => install.versions());
ipcMain.handle('status', (_e, version) => game.status(path.join(app.getPath('userData'), 'game'), version));
ipcMain.handle('install', async (e, opts) => {
  const send = (p) => { if (!e.sender.isDestroyed()) e.sender.send('progress', p); };
  try {
    return await install.installAll(opts, send);
  } catch (err) {
    return { ok: false, message: String(err && err.message ? err.message : err) };
  }
});
ipcMain.handle('open-folder', (_e, version) => shell.openPath(path.join(app.getPath('userData'), 'game', 'instances', version)));

// прямой запуск игры (как у TLauncher)
ipcMain.handle('play', async (e, opts) => {
  if (child) return { ok: false, message: 'Игра уже запущена' };
  const send = (ch, p) => { if (!e.sender.isDestroyed()) e.sender.send(ch, p); };
  const io = {
    log: (l) => send('log', String(l)),
    progress: (p) => send('progress', p),
    onExit: (code) => { child = null; send('game-exit', code); if (win && opts.minimize) { win.show(); win.focus(); } }
  };
  try {
    child = await game.play({
      version: opts.version, nick: opts.nick, ramGb: opts.ramGb, withMod: opts.withMod !== false,
      root: path.join(app.getPath('userData'), 'game'),
      bundledDir: install.bundledModsDir(), officialMc: install.mcDir()
    }, io);
    if (win && opts.minimize) setTimeout(() => win && win.minimize(), 1500);
    return { ok: true };
  } catch (err) {
    child = null;
    return { ok: false, message: String(err && err.message ? err.message : err) };
  }
});
ipcMain.handle('stop', () => { if (child) { child.kill(); return true; } return false; });
ipcMain.handle('launch', () => install.launchOfficial());
ipcMain.on('win-min', () => win && win.minimize());
ipcMain.on('win-close', () => app.quit());
