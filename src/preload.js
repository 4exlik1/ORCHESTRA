const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("orchestra", Object.freeze({
  appName: "ORCHESTRA",
  version: "0.1.0",
  minecraft: Object.freeze({
    listVersions: forceRefresh => ipcRenderer.invoke("minecraft:list-versions", Boolean(forceRefresh))
  }),
  updater: Object.freeze({
    check: () => ipcRenderer.invoke("updater:check"),
    onStatus: callback => {
      if (typeof callback !== "function") return;
      ipcRenderer.on("updater:status", (_event, payload) => callback(payload));
    }
  })
}));
