const { app, BrowserWindow, dialog, ipcMain } = require("electron");
const path = require("node:path");
const { autoUpdater } = require("electron-updater");

const VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
let manifestCache = null;
let manifestFetchedAt = 0;
let mainWindow = null;

function sendUpdaterStatus(status, detail = "") {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send("updater:status", { status, detail });
  }
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1240, height: 780, minWidth: 980, minHeight: 640,
    backgroundColor: "#090b12", title: "ORCHESTRA", autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true, nodeIntegration: false, sandbox: true
    }
  });
  mainWindow.loadFile(path.join(__dirname, "index.html"));
  mainWindow.on("closed", () => { mainWindow = null; });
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
      .map(item => ({ id: item.id, type: item.type, releaseTime: item.releaseTime }));

    manifestCache = { latest: data.latest || {}, versions, total: data.versions.length };
    manifestFetchedAt = Date.now();
    return { ok: true, ...manifestCache, cached: false };
  } catch (error) {
    return { ok: false, message: error.name === "TimeoutError"
      ? "Сервер версий не ответил вовремя. Проверь интернет."
      : (error.message || "Не удалось загрузить список версий Minecraft.") };
  }
});

ipcMain.handle("updater:check", async () => {
  if (!app.isPackaged) {
    return { ok: false, message: "Автообновление работает в установленной сборке, не в режиме разработки." };
  }
  try {
    await autoUpdater.checkForUpdates();
    return { ok: true };
  } catch (error) {
    const message = error.message || "Не удалось проверить обновления.";
    sendUpdaterStatus("error", message);
    return { ok: false, message };
  }
});

function setupUpdater() {
  if (!app.isPackaged) {
    sendUpdaterStatus("development", "Автообновление будет доступно в установленной версии.");
    return;
  }

  autoUpdater.autoDownload = true;
  autoUpdater.autoInstallOnAppQuit = true;

  autoUpdater.on("checking-for-update", () =>
    sendUpdaterStatus("checking", "Проверяем наличие обновлений…"));
  autoUpdater.on("update-available", info =>
    sendUpdaterStatus("available", `Найдена версия ${info.version}. Начинаем загрузку…`));
  autoUpdater.on("update-not-available", () =>
    sendUpdaterStatus("current", "Установлена последняя версия ORCHESTRA."));
  autoUpdater.on("download-progress", progress =>
    sendUpdaterStatus("downloading", `Загрузка обновления: ${Math.round(progress.percent)}%`));
  autoUpdater.on("error", error =>
    sendUpdaterStatus("error", error.message || "Ошибка автообновления."));
  autoUpdater.on("update-downloaded", async info => {
    sendUpdaterStatus("downloaded", `Обновление ${info.version} готово к установке.`);
    if (!mainWindow || mainWindow.isDestroyed()) return;
    const answer = await dialog.showMessageBox(mainWindow, {
      type: "info",
      title: "ORCHESTRA обновлена",
      message: `Обновление ${info.version} скачано.`,
      detail: "Перезапустить приложение сейчас, чтобы установить его?",
      buttons: ["Перезапустить", "Позже"],
      defaultId: 0,
      cancelId: 1
    });
    if (answer.response === 0) autoUpdater.quitAndInstall();
  });

  setTimeout(() => {
    autoUpdater.checkForUpdates().catch(error =>
      sendUpdaterStatus("error", error.message || "Не удалось проверить обновления."));
  }, 4000);
}

app.whenReady().then(() => {
  createWindow();
  setupUpdater();
  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
