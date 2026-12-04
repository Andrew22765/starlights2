const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('api', {
  versions: () => ipcRenderer.invoke('versions'),
  status: (v) => ipcRenderer.invoke('status', v),
  install: (opts) => ipcRenderer.invoke('install', opts),
  openFolder: (v) => ipcRenderer.invoke('open-folder', v),
  launch: () => ipcRenderer.invoke('launch'),
  minimize: () => ipcRenderer.send('win-min'),
  close: () => ipcRenderer.send('win-close'),
  play: (opts) => ipcRenderer.invoke('play', opts),
  stop: () => ipcRenderer.invoke('stop'),
  onLog: (cb) => ipcRenderer.on('log', (_e, l) => cb(l)),
  onExit: (cb) => ipcRenderer.on('game-exit', (_e, c) => cb(c)),
  onProgress: (cb) => ipcRenderer.on('progress', (_e, p) => cb(p))
});
