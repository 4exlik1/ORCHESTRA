const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("orchestra", Object.freeze({
  appName: "ORCHESTRA",
  version: "0.1.0",
  minecraft: Object.freeze({
    listVersions: forceRefresh => ipcRenderer.invoke("minecraft:list-versions", Boolean(forceRefresh))
  })
}));
