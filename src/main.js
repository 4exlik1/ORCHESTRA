const { app, BrowserWindow, dialog, ipcMain, safeStorage } = require("electron");
const path = require("node:path");
const fs = require("node:fs");
const { autoUpdater } = require("electron-updater");

const VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
let manifestCache = null;
let manifestFetchedAt = 0;
let mainWindow = null;
let gameLauncher = null;
let gameStarting = false;
let gameRunning = false;
let account = null;

const accountFile = () => path.join(app.getPath("userData"), "account.bin");
function send(channel, payload) {
  if (mainWindow && !mainWindow.isDestroyed()) mainWindow.webContents.send(channel, payload);
}
function sendUpdaterStatus(status, detail = "") { send("updater:status", { status, detail }); }
function sendGameStatus(status, detail = "", progress = null) { send("minecraft:status", { status, detail, progress }); }

function loadSavedAccount() {
  try {
    if (!safeStorage.isEncryptionAvailable() || !fs.existsSync(accountFile())) return null;
    return JSON.parse(safeStorage.decryptString(fs.readFileSync(accountFile())));
  } catch { return null; }
}
function saveAccount(value) {
  if (!safeStorage.isEncryptionAvailable()) throw new Error("Защищённое хранилище Windows недоступно. Вход не будет сохранён.");
  fs.mkdirSync(path.dirname(accountFile()), { recursive: true });
  fs.writeFileSync(accountFile(), safeStorage.encryptString(JSON.stringify(value)));
}
function clearAccount() {
  account = null;
  try { fs.rmSync(accountFile(), { force: true }); } catch {}
}
function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1240, height: 780, minWidth: 900, minHeight: 620,
    backgroundColor: "#090d12", title: "ORCHESTRA", autoHideMenuBar: true,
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
    const versions = data.versions.filter(item => ["release", "snapshot"].includes(item.type))
      .slice(0, 100).map(item => ({ id: item.id, type: item.type, releaseTime: item.releaseTime }));
    manifestCache = { latest: data.latest || {}, versions, total: data.versions.length };
    manifestFetchedAt = Date.now();
    return { ok: true, ...manifestCache, cached: false };
  } catch (error) {
    return { ok: false, message: error.name === "TimeoutError"
      ? "Сервер версий не ответил вовремя. Проверь интернет."
      : (error.message || "Не удалось загрузить список версий Minecraft.") };
  }
});

ipcMain.handle("account:status", async () => ({
  connected: Boolean(account), username: account?.name || account?.username || "Игрок"
}));
ipcMain.handle("account:login", async () => {
  if (!mainWindow || mainWindow.isDestroyed()) return { ok: false, message: "Окно лаунчера недоступно." };
  try {
    sendGameStatus("auth", "Открываем безопасное окно Microsoft…");
    const EMLLib = await import("eml-lib");
    const MicrosoftAuth = EMLLib.MicrosoftAuth || EMLLib.default?.MicrosoftAuth;
    if (!MicrosoftAuth) throw new Error("Не удалось загрузить модуль Microsoft Authentication.");
    const auth = new MicrosoftAuth(mainWindow);
    const authenticated = await auth.auth();
    if (!authenticated) throw new Error("Microsoft не вернул данные аккаунта.");
    account = authenticated;
    try { saveAccount(account); }
    catch (storageError) { account = null; throw storageError; }
    send("account:status", { connected: true, username: account.name || account.username || "Игрок" });
    sendGameStatus("idle", "Аккаунт Microsoft подключён.");
    return { ok: true, username: account.name || account.username || "Игрок" };
  } catch (error) {
    sendGameStatus("idle", "");
    return { ok: false, message: error.message || "Не удалось войти через Microsoft." };
  }
});
ipcMain.handle("account:logout", async () => {
  clearAccount();
  send("account:status", { connected: false, username: "Гость" });
  sendGameStatus("idle", "Аккаунт отключён.");
  return { ok: true };
});

ipcMain.handle("minecraft:launch", async (_event, version) => {
  if (gameStarting || gameRunning) return { ok: false, message: gameRunning ? "Minecraft уже запущена." : "Minecraft уже запускается." };
  if (!account) return { ok: false, message: "Сначала войди через Microsoft." };
  if (typeof version !== "string" || !/^[0-9A-Za-z._-]{1,40}$/.test(version)) {
    return { ok: false, message: "Выбери корректную версию Minecraft." };
  }
  gameStarting = true;
  gameRunning = false;
  sendGameStatus("preparing", `Подготавливаем Minecraft ${version}…`, 0);
  try {
    const EMLLib = await import("eml-lib");
    const Launcher = EMLLib.Launcher || EMLLib.default?.Launcher;
    if (!Launcher) throw new Error("Не удалось загрузить игровой движок.");
    gameLauncher = new Launcher({
      root: "orchestra",
      account,
      minecraft: { version, loader: { loader: "vanilla" } },
      java: { install: "auto" },
      storage: "shared",
      cleaning: { enabled: false },
      memory: { min: 1024, max: 4096 },
      window: { width: 1280, height: 720, fullscreen: false }
    });
    const steps = {
      launch_compute_download: "Проверяем файлы игры…",
      launch_download: "Скачиваем файлы Minecraft…",
      launch_install_loader: "Устанавливаем игровые компоненты…",
      launch_copy_assets: "Подготавливаем ресурсы…",
      launch_extract_natives: "Подготавливаем библиотеки…",
      launch_check_java: "Проверяем Java…",
      launch_launch: "Запускаем Minecraft…",
      launch_crash: "Minecraft завершил работу с ошибкой."
    };
    for (const [event, detail] of Object.entries(steps)) {
      gameLauncher.on(event, data => {
        let progress = null;
        if (event === "launch_download") {
          const downloaded = Number(data?.downloaded?.amount);
          const total = Number(data?.total?.amount);
          if (Number.isFinite(downloaded) && Number.isFinite(total) && total > 0) {
            progress = Math.max(0, Math.min(100, Math.round(downloaded / total * 100)));
          }
        }
        sendGameStatus(event, detail, progress);
      });
    }
    gameLauncher.on("launch_close", code => {
      gameStarting = false;
      gameRunning = false;
      gameLauncher = null;
      sendGameStatus("closed", code === 0 ? "Minecraft закрыта." : `Minecraft завершилась с кодом ${code}.`);
    });
    gameLauncher.on("launch_crash", data => {
      sendGameStatus("error", data?.crashData || "Minecraft завершилась с ошибкой.");
    });
    gameLauncher.on("download_error", data => {
      sendGameStatus("error", data?.message || "Не удалось скачать файл игры.");
    });
    const activeLauncher = gameLauncher;
    await activeLauncher.launch();
    if (gameLauncher === activeLauncher) {
      gameStarting = false;
      gameRunning = true;
      sendGameStatus("launched", "Minecraft запущена.");
    }
    return { ok: true };
  } catch (error) {
    gameStarting = false;
    gameRunning = false;
    gameLauncher = null;
    const message = error.message || "Не удалось установить или запустить Minecraft.";
    sendGameStatus("error", message);
    return { ok: false, message };
  }
});

ipcMain.handle("updater:check", async () => {
  if (!app.isPackaged) return { ok: false, message: "Автообновление работает в установленной сборке, не в режиме разработки." };
  try { await autoUpdater.checkForUpdates(); return { ok: true }; }
  catch (error) {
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
  autoUpdater.on("checking-for-update", () => sendUpdaterStatus("checking", "Проверяем наличие обновлений…"));
  autoUpdater.on("update-available", info => sendUpdaterStatus("available", `Найдена версия ${info.version}. Начинаем загрузку…`));
  autoUpdater.on("update-not-available", () => sendUpdaterStatus("current", "Установлена последняя версия ORCHESTRA."));
  autoUpdater.on("download-progress", progress => sendUpdaterStatus("downloading", `Загрузка обновления: ${Math.round(progress.percent)}%`));
  autoUpdater.on("error", error => sendUpdaterStatus("error", error.message || "Ошибка автообновления."));
  autoUpdater.on("update-downloaded", async info => {
    sendUpdaterStatus("downloaded", `Обновление ${info.version} готово к установке.`);
    if (!mainWindow || mainWindow.isDestroyed()) return;
    const answer = await dialog.showMessageBox(mainWindow, {
      type: "info", title: "ORCHESTRA обновлена", message: `Обновление ${info.version} скачано.`,
      detail: "Перезапустить приложение сейчас, чтобы установить его?",
      buttons: ["Перезапустить", "Позже"], defaultId: 0, cancelId: 1
    });
    if (answer.response === 0) autoUpdater.quitAndInstall();
  });
  setTimeout(() => autoUpdater.checkForUpdates().catch(error =>
    sendUpdaterStatus("error", error.message || "Не удалось проверить обновления.")), 4000);
}

app.whenReady().then(() => {
  account = loadSavedAccount();
  createWindow();
  setupUpdater();
  app.on("activate", () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});
app.on("window-all-closed", () => { if (process.platform !== "darwin") app.quit(); });
