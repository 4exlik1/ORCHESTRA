const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("orchestra", Object.freeze({
  appName: "ORCHESTRA",
  version: "0.1.0",
  legacy: Object.freeze({
    getPath: () => ipcRenderer.invoke("legacy:get-path"),
    choosePath: () => ipcRenderer.invoke("legacy:choose-path"),
    launch: version => ipcRenderer.invoke("legacy:launch", version)
  }),
  updater: Object.freeze({
    check: () => ipcRenderer.invoke("updater:check"),
    onStatus: callback => {
      if (typeof callback !== "function") return;
      ipcRenderer.on("updater:status", (_event, payload) => callback(payload));
    }
  })
}));
