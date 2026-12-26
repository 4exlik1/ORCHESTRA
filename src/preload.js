const { contextBridge, ipcRenderer } = require("electron");

function subscribe(channel, callback) {
  if (typeof callback !== "function") return () => {};
  const listener = (_event, payload) => callback(payload);
  ipcRenderer.on(channel, listener);
  return () => ipcRenderer.removeListener(channel, listener);
}

contextBridge.exposeInMainWorld("orchestra", Object.freeze({
  appName: "ORCHESTRA",
  version: ipcRenderer.sendSync("app:version"),
  minecraft: Object.freeze({
    listVersions: forceRefresh => ipcRenderer.invoke("minecraft:list-versions", Boolean(forceRefresh)),
    launch: (version, loader = "vanilla") => ipcRenderer.invoke("minecraft:launch", { version, loader }),
    onStatus: callback => subscribe("minecraft:status", callback)
  }),
  account: Object.freeze({
    status: () => ipcRenderer.invoke("account:status"),
    login: () => ipcRenderer.invoke("account:login"),
    logout: () => ipcRenderer.invoke("account:logout"),
    onStatus: callback => subscribe("account:status", callback)
  }),
  mods: Object.freeze({
    search: options => ipcRenderer.invoke("mods:search", options || {}),
    install: options => ipcRenderer.invoke("mods:install", options || {}),
    list: options => ipcRenderer.invoke("mods:list", options || {}),
    remove: options => ipcRenderer.invoke("mods:remove", options || {}),
    openFolder: options => ipcRenderer.invoke("mods:open-folder", options || {}),
    openArchive: () => ipcRenderer.invoke("mods:open-archive")
  }),
  updater: Object.freeze({
    check: () => ipcRenderer.invoke("updater:check"),
    onStatus: callback => subscribe("updater:status", callback)
  })
}));
