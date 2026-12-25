const { app, BrowserWindow, ipcMain } = require("electron");
const path = require("node:path");

const VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
let manifestCache = null;
let manifestFetchedAt = 0;

function createWindow() {
  const window = new BrowserWindow({
    width: 1240, height: 780, minWidth: 980, minHeight: 640,
    backgroundColor: "#090b12", title: "ORCHESTRA", autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true, nodeIntegration: false, sandbox: true
    }
  });
  window.loadFile(path.join(__dirname, "index.html"));
}

ipcMain.handle("minecraft:list-versions", async (_event, forceRefresh = false) => {
  const cacheIsFresh = manifestCache && Date.now() - manifestFetchedAt < 10 * 60 * 1000;
  if (cacheIsFresh && !forceRefresh) return { ok: true, ...manifestCache, cached: true };

  try {
    const response = await fetch(VERSION_MANIFEST_URL, {
      headers: { "User-Agent": "ORCHESTRA-Launcher/0.1.0" },
      signal: AbortSignal.timeout(15000)
    });
    if (!response.ok) throw new Error(`Официальный сервер вернул HTTP ${response.status}`);
    const data = await response.json();
    if (!Array.isArray(data.versions)) throw new Error("Сервер вернул неизвестный формат списка версий.");

    const versions = data.versions
      .filter(item => ["release", "snapshot"].includes(item.type))
      .slice(0, 100)
      .map(item => ({
        id: item.id,
        type: item.type,
        releaseTime: item.releaseTime,
      }));

    manifestCache = {
      latest: data.latest || {},
      versions,
      total: data.versions.length
    };
    manifestFetchedAt = Date.now();
    return { ok: true, ...manifestCache, cached: false };
  } catch (error) {
    return { ok: false, message: error.name === "TimeoutError"
      ? "Сервер версий не ответил вовремя. Проверь интернет."
      : (error.message || "Не удалось загрузить список версий Minecraft.") };
  }
});

app.whenReady().then(() => {
  createWindow();
  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
