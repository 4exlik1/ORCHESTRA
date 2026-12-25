const { app, BrowserWindow, dialog, ipcMain } = require("electron");
const path = require("node:path");
const fs = require("node:fs");
const { spawn } = require("node:child_process");
const { autoUpdater } = require("electron-updater");

let mainWindow;
let settings = {};

function settingsFile() {
  return path.join(app.getPath("userData"), "launcher-settings.json");
}

function loadSettings() {
  try {
    settings = JSON.parse(fs.readFileSync(settingsFile(), "utf8"));
  } catch {
    settings = {};
  }
}

function saveSettings() {
  fs.mkdirSync(path.dirname(settingsFile()), { recursive: true });
  fs.writeFileSync(settingsFile(), JSON.stringify(settings, null, 2), "utf8");
}

function sendUpdaterStatus(status, detail = "") {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send("updater:status", { status, detail });
  }
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1240,
    height: 780,
    minWidth: 980,
    minHeight: 640,
    backgroundColor: "#090b12",
    title: "ORCHESTRA",
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });

  mainWindow.loadFile(path.join(__dirname, "index.html"));
  mainWindow.on("closed", () => { mainWindow = null; });
}

function setupLegacyLauncherHandlers() {
  ipcMain.handle("legacy:get-path", () => settings.legacyLauncherPath || "");

  ipcMain.handle("legacy:choose-path", async () => {
    const result = await dialog.showOpenDialog(mainWindow, {
      title: "Выбери Legacy Launcher",
      properties: ["openFile"],
      filters: [{ name: "Legacy Launcher", extensions: ["exe"] }]
    });

    if (result.canceled || !result.filePaths[0]) return { canceled: true };
    settings.legacyLauncherPath = result.filePaths[0];
    saveSettings();
    return { canceled: false, path: settings.legacyLauncherPath };
  });

  ipcMain.handle("legacy:launch", async (_event, version) => {
    const executable = settings.legacyLauncherPath;
    if (!executable || !fs.existsSync(executable)) {
      return { ok: false, message: "Сначала укажи файл Legacy Launcher в настройках." };
    }
    if (typeof version !== "string" || !/^[0-9A-Za-z._-]{1,32}$/.test(version)) {
      return { ok: false, message: "Выбрана некорректная версия Minecraft." };
    }

    try {
      const child = spawn(executable, ["--version", version, "--launch"], {
        detached: true,
        stdio: "ignore",
        windowsHide: false
      });
      child.unref();
      return { ok: true };
    } catch (error) {
      return { ok: false, message: error.message || "Не удалось запустить Legacy Launcher." };
    }
  });
}

function setupUpdater() {
  if (!app.isPackaged) {
    sendUpdaterStatus("development", "Проверка обновлений доступна в установленной сборке.");
    return;
  }

  autoUpdater.autoDownload = true;
  autoUpdater.autoInstallOnAppQuit = true;

  autoUpdater.on("checking-for-update", () => sendUpdaterStatus("checking", "Проверяем обновления…"));
  autoUpdater.on("update-available", info => sendUpdaterStatus("available", `Найдена версия ${info.version}. Загружаем…`));
  autoUpdater.on("update-not-available", () => sendUpdaterStatus("current", "Установлена последняя версия."));
  autoUpdater.on("download-progress", progress => {
    sendUpdaterStatus("downloading", `Загрузка обновления: ${Math.round(progress.percent)}%`);
  });
  autoUpdater.on("error", error => sendUpdaterStatus("error", error.message || "Ошибка проверки обновлений."));
  autoUpdater.on("update-downloaded", async info => {
    sendUpdaterStatus("downloaded", `Версия ${info.version} готова к установке.`);
    const result = await dialog.showMessageBox(mainWindow, {
      type: "info",
      title: "ORCHESTRA обновлена",
      message: `Обновление ${info.version} скачано.`,
      detail: "Перезапустить ORCHESTRA сейчас, чтобы установить обновление?",
      buttons: ["Перезапустить", "Позже"],
      defaultId: 0,
      cancelId: 1
    });
    if (result.response === 0) autoUpdater.quitAndInstall();
  });

  setTimeout(() => {
    autoUpdater.checkForUpdates().catch(error => {
      sendUpdaterStatus("error", error.message || "Не удалось проверить обновления.");
    });
  }, 3500);
}

app.whenReady().then(() => {
  loadSettings();
  setupLegacyLauncherHandlers();
  createWindow();
  setupUpdater();

  ipcMain.handle("updater:check", async () => {
    if (!app.isPackaged) {
      return { ok: false, message: "Сначала собери и установи ORCHESTRA." };
    }
    try {
      await autoUpdater.checkForUpdates();
      return { ok: true };
    } catch (error) {
      return { ok: false, message: error.message || "Не удалось проверить обновления." };
    }
  });

  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) createWindow();
  });
});

app.on("window-all-closed", () => {
  if (process.platform !== "darwin") app.quit();
});
