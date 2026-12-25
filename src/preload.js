// A deliberately minimal bridge. Privileged launcher operations will be
// exposed here only after their security and authentication flows are designed.
const { contextBridge } = require("electron");

contextBridge.exposeInMainWorld("orchestra", Object.freeze({
  appName: "ORCHESTRA",
  version: "0.1.0"
}));
