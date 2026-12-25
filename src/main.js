const { app, BrowserWindow, dialog, ipcMain, safeStorage, shell } = require("electron");
const path = require("node:path");
const fs = require("node:fs");
const { autoUpdater } = require("electron-updater");

const VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
const TARGET_MINECRAFT_VERSION = "1.21.11";
const GAME_ROOT = () => path.join(app.getPath("appData"), ".orchestra");
const MODS_DIR = () => path.join(GAME_ROOT(), "mods");
const MOD_ARCHIVE_DIR = () => path.join(GAME_ROOT(), "versions-archive");
const curseForgeKeyFile = () => path.join(app.getPath("userData"), "curseforge-key.bin");
let curseForgeApiKey = null;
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

function accountStatus() {
  const username = account?.name || account?.username || account?.profile?.name || "Игрок";
  const rawId = account?.uuid || account?.profile?.id || account?.profile?.uuid || "";
  const uuid = String(rawId).replace(/-/g, "");
  const avatarUrl = /^[0-9a-f]{32}$/i.test(uuid)
    ? `https://mc-heads.net/avatar/${uuid}/64`
    : (/^[A-Za-z0-9_]{1,16}$/.test(username) ? `https://mc-heads.net/avatar/${encodeURIComponent(username)}/64` : null);
  return { connected: Boolean(account), username: account ? username : "Гость", avatarUrl };
}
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
function loadCurseForgeKey() {
  try { if (safeStorage.isEncryptionAvailable() && fs.existsSync(curseForgeKeyFile())) return safeStorage.decryptString(fs.readFileSync(curseForgeKeyFile())); } catch {}
  return null;
}
function saveCurseForgeKey(value) {
  if (!safeStorage.isEncryptionAvailable()) throw new Error("Защищённое хранилище Windows недоступно.");
  fs.writeFileSync(curseForgeKeyFile(), safeStorage.encryptString(value));
  curseForgeApiKey = value;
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
    const versions = data.versions.filter(item => ["release", "snapshot", "old_alpha", "old_beta"].includes(item.type))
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

ipcMain.handle("account:status", async () => accountStatus());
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
    send("account:status", accountStatus());
    sendGameStatus("idle", "Аккаунт Microsoft подключён.");
    return { ok: true, username: account.name || account.username || "Игрок" };
  } catch (error) {
    sendGameStatus("idle", "");
    return { ok: false, message: error.message || "Не удалось войти через Microsoft." };
  }
});
ipcMain.handle("account:logout", async () => {
  clearAccount();
  send("account:status", accountStatus());
  sendGameStatus("idle", "Аккаунт отключён.");
  return { ok: true };
});

async function fetchModrinthJson(url) {
  const response = await fetch(url, {
    headers: { "User-Agent": "ORCHESTRA/0.2.7 (https://github.com/4exlik1/ORCHESTRA)" },
    signal: AbortSignal.timeout(25000)
  });
  if (!response.ok) {
    let detail = "";
    try { detail = (await response.json()).description || ""; } catch {}
    throw new Error(detail || "Modrinth вернул HTTP " + response.status);
  }
  return response.json();
}
function safeModFilename(name) {
  const clean = path.basename(String(name || "mod.jar")).replace(/[^a-zA-Z0-9._+-]/g, "_");
  if (!clean.toLowerCase().endsWith(".jar")) throw new Error("Сервер вернул файл, который не является JAR-модом.");
  return clean;
}
async function downloadModFile(url, filename, expectedHash, hashAlgorithm = "sha512", targetDirectory = MODS_DIR()) {
  const parsed = new URL(url);
  if (parsed.protocol !== "https:" || !["cdn.modrinth.com", "mediafilez.forgecdn.net", "edge.forgecdn.net", "github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com"].includes(parsed.hostname)) {
    throw new Error("Источник файла не прошёл проверку безопасности.");
  }
  const response = await fetch(parsed, { signal: AbortSignal.timeout(60000) });
  if (!response.ok) throw new Error("Не удалось скачать мод (HTTP " + response.status + ").");
  const buffer = Buffer.from(await response.arrayBuffer());
  if (buffer.length > 200 * 1024 * 1024) throw new Error("Файл слишком большой (лимит 200 МБ).");
  if (expectedHash) {
    const actual = require("node:crypto").createHash(hashAlgorithm).update(buffer).digest("hex");
    if (actual.toLowerCase() !== expectedHash.toLowerCase()) throw new Error("Контрольная сумма мода не совпала. Файл не установлен.");
  }
  fs.mkdirSync(targetDirectory, { recursive: true });
  const target = path.join(targetDirectory, safeModFilename(filename));
  const temporary = target + ".download";
  try {
    fs.writeFileSync(temporary, buffer);
    fs.renameSync(temporary, target);
  } catch (error) {
    try { fs.rmSync(temporary, { force: true }); } catch {}
    throw error;
  }
}
function validateModProfile(version, loader) {
  if (typeof version !== "string" || !/^[0-9A-Za-z._-]{1,40}$/.test(version)) throw new Error("Выбери корректную версию Minecraft.");
  if (!["fabric", "forge"].includes(loader)) throw new Error("Каталог модов доступен для Fabric и Forge. Выбери загрузчик в разделе «Версии игры».");
}
function modrinthFacets(version, loader) {
  return encodeURIComponent(JSON.stringify([["project_type:mod"], ["versions:" + version], ["categories:" + loader]]));
}
async function installModrinthVersion(versionId, targetDirectory, gameVersion, loader, visited = new Set()) {
  if (visited.has(versionId)) return;
  visited.add(versionId);
  const version = await fetchModrinthJson("https://api.modrinth.com/v2/version/" + encodeURIComponent(versionId));
  if (!version.game_versions?.includes(gameVersion) || !version.loaders?.includes(loader)) {
    throw new Error("Одна из зависимостей несовместима с выбранным профилем.");
  }
  for (const dep of (version.dependencies || []).filter(item => item.dependency_type === "required")) {
    let dependencyVersion = dep.version_id;
    if (!dependencyVersion && dep.project_id) {
      const url = "https://api.modrinth.com/v2/project/" + encodeURIComponent(dep.project_id) +
        "/version?loaders=" + encodeURIComponent(JSON.stringify([loader])) +
        "&game_versions=" + encodeURIComponent(JSON.stringify([gameVersion]));
      const versions = await fetchModrinthJson(url);
      const compatible = versions.find(item => item.version_type === "release") || versions[0];
      dependencyVersion = compatible?.id;
    }
    if (dependencyVersion) await installModrinthVersion(dependencyVersion, targetDirectory, gameVersion, loader, visited);
  }
  const file = (version.files || []).find(item => item.primary) || version.files?.[0];
  if (!file?.url) throw new Error("У этой версии мода нет доступного файла.");
  await downloadModFile(file.url, file.filename, file.hashes?.sha512, "sha512", targetDirectory);
}
ipcMain.handle("mods:search", async (_event, request = {}) => {
  try {
    const query = String(request.query || "").trim().slice(0, 100);
    const version = String(request.version || "");
    const loader = String(request.loader || "");
    validateModProfile(version, loader);
    const facets = modrinthFacets(version, loader);
    const url = "https://api.modrinth.com/v2/search?query=" + encodeURIComponent(query) +
      "&facets=" + facets + "&index=" + (query ? "relevance" : "downloads") + "&limit=24";
    const data = await fetchModrinthJson(url);
    return {
      ok: true, total: Number(data.total_hits || 0),
      items: (data.hits || []).map(item => ({
        id: item.project_id, slug: item.slug, title: item.title,
        description: item.description, downloads: item.downloads,
        icon: item.icon_url, author: item.author,
        categories: item.categories || [], versions: item.versions || [],
        url: "https://modrinth.com/mod/" + encodeURIComponent(item.slug || item.project_id)
      }))
    };
  } catch (error) { return { ok: false, message: error.message || "Не удалось выполнить поиск Modrinth." }; }
});
ipcMain.handle("mods:install", async (_event, request = {}) => {
  try {
    const projectId = String(request.projectId || "");
    const version = String(request.version || "");
    const loader = String(request.loader || "");
    validateModProfile(version, loader);
    if (!/^[A-Za-z0-9_-]{2,64}$/.test(projectId)) throw new Error("Некорректный ID проекта Modrinth.");
    const versionsUrl = "https://api.modrinth.com/v2/project/" + encodeURIComponent(projectId) +
      "/version?loaders=" + encodeURIComponent(JSON.stringify([loader])) +
      "&game_versions=" + encodeURIComponent(JSON.stringify([version]));
    const versions = await fetchModrinthJson(versionsUrl);
    const compatible = versions.find(item => item.version_type === "release") || versions[0];
    if (!compatible) throw new Error("Для Minecraft " + version + " и " + loader.toUpperCase() + " совместимая версия не найдена.");
    const targetDirectory = profileModsDir(version, loader);
    await installModrinthVersion(compatible.id, targetDirectory, version, loader);
    return { ok: true, message: "Мод и обязательные зависимости установлены в профиль " + version + " · " + loader.toUpperCase() + "." };
  } catch (error) { return { ok: false, message: error.message || "Не удалось установить мод." }; }
});
ipcMain.handle("mods:list", async (_event, request = {}) => {
  try {
    const version = String(request.version || "");
    const loader = String(request.loader || "");
    validateModProfile(version, loader);
    const directory = profileModsDir(version, loader);
    fs.mkdirSync(directory, { recursive: true });
    const files = fs.readdirSync(directory, { withFileTypes: true })
      .filter(entry => entry.isFile() && entry.name.toLowerCase().endsWith(".jar"))
      .map(entry => {
        const fullPath = path.join(directory, entry.name);
        return { name: entry.name, size: fs.statSync(fullPath).size, internal: /^ORCHESTRA-Fabric-/i.test(entry.name) };
      });
    return { ok: true, files, directory };
  } catch (error) { return { ok: false, message: error.message, files: [] }; }
});
ipcMain.handle("mods:remove", async (_event, request = {}) => {
  try {
    const version = String(request.version || "");
    const loader = String(request.loader || "");
    const filename = String(request.filename || "");
    validateModProfile(version, loader);
    if (!filename || path.basename(filename) !== filename || !filename.toLowerCase().endsWith(".jar")) throw new Error("Некорректное имя файла.");
    if (/^ORCHESTRA-Fabric-/i.test(filename)) throw new Error("Встроенный ORCHESTRA Client нельзя удалить из этого списка.");
    const directory = profileModsDir(version, loader);
    const target = path.join(directory, filename);
    if (!fs.existsSync(target)) throw new Error("Файл уже отсутствует в профиле.");
    fs.rmSync(target, { force: true });
    return { ok: true, message: "Мод удалён из выбранного профиля." };
  } catch (error) { return { ok: false, message: error.message || "Не удалось удалить мод." }; }
});
ipcMain.handle("mods:open-folder", async (_event, request = {}) => {
  try {
    const version = String(request.version || "");
    const loader = String(request.loader || "");
    validateModProfile(version, loader);
    const directory = profileModsDir(version, loader);
    fs.mkdirSync(directory, { recursive: true });
    const result = await shell.openPath(directory);
    return result ? { ok: false, message: result } : { ok: true };
  } catch (error) { return { ok: false, message: error.message }; }
});
ipcMain.handle("mods:open-archive", async () => {
  fs.mkdirSync(MOD_ARCHIVE_DIR(), { recursive: true });
  const result = await shell.openPath(MOD_ARCHIVE_DIR());
  return result ? { ok: false, message: result } : { ok: true, path: MOD_ARCHIVE_DIR() };
});

function archivePreviousOrchestraMods(keepName = null) {
  fs.mkdirSync(MOD_ARCHIVE_DIR(), { recursive: true });
  const sourceDir = MODS_DIR();
  if (!fs.existsSync(sourceDir)) return 0;
  const previous = fs.readdirSync(sourceDir).filter(name =>
    /^ORCHESTRA-Fabric-1\\.21\\.11-.*\\.jar$/i.test(name) && name !== keepName
  );
  for (const name of previous) {
    const source = path.join(sourceDir, name);
    let archivedName = `${Date.now()}-${name}`;
    let suffix = 1;
    while (fs.existsSync(path.join(MOD_ARCHIVE_DIR(), archivedName))) {
      archivedName = `${Date.now()}-${suffix++}-${name}`;
    }
    fs.renameSync(source, path.join(MOD_ARCHIVE_DIR(), archivedName));
  }
  return previous.length;
}
async function ensureOrchestraClientMod() {
  fs.mkdirSync(MODS_DIR(), { recursive: true });
  const installed = fs.readdirSync(MODS_DIR()).filter(name =>
    /^ORCHESTRA-Fabric-1\.21\.11-\d+\.\d+\.\d+\.jar$/i.test(name)
  );
  const response = await fetch("https://api.github.com/repos/4exlik1/ORCHESTRA/releases/latest", {
    headers: { "Accept": "application/vnd.github+json", "User-Agent": "ORCHESTRA-Launcher/0.2.1" },
    signal: AbortSignal.timeout(20000)
  });
  if (!response.ok) {
    if (installed.length) {
      archivePreviousOrchestraMods(installed[0]);
      return { updated: false, version: installed[0] };
    }
    throw new Error("Не удалось проверить обновление ORCHESTRA Client. Проверь интернет и повтори запуск.");
  }
  const release = await response.json();
  // Deliberately accept only the runtime JAR. The old loose pattern also matched
  // *-sources.jar, which contains source files but no loadable .class files.
  const asset = (release.assets || []).find(item =>
    /^ORCHESTRA-Fabric-1\.21\.11-\d+\.\d+\.\d+\.jar$/i.test(item.name)
  );
  if (!asset) {
    if (installed.length) {
      archivePreviousOrchestraMods(installed[0]);
      return { updated: false, version: installed[0] };
    }
    throw new Error("В последнем GitHub Release не найден исполняемый Fabric JAR ORCHESTRA.");
  }
  const currentName = installed.find(name => name === asset.name);
  if (currentName) {
    archivePreviousOrchestraMods(currentName);
    return { updated: false, version: currentName };
  }
  sendGameStatus("preparing", "Найдена новая версия ORCHESTRA Client. Скачиваем…", 0);
  const digest = typeof asset.digest === "string" && asset.digest.startsWith("sha256:") ? asset.digest.slice(7) : null;
  await downloadModFile(asset.browser_download_url, asset.name, digest, "sha256");
  // Move older ORCHESTRA JARs (including accidental sources JARs) out of mods
  // so Fabric cannot load them. They remain available in versions-archive.
  archivePreviousOrchestraMods(asset.name);
  return { updated: true, version: asset.name };
}
async function ensureFabricApiMod() {
  const hasApi = fs.existsSync(MODS_DIR()) && fs.readdirSync(MODS_DIR()).some(name => /^fabric-api-.*1\.21\.11.*\.jar$/i.test(name));
  if (hasApi) return;
  const versions = await fetchModrinthJson("https://api.modrinth.com/v2/project/P7dR8mSH/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22" + TARGET_MINECRAFT_VERSION + "%22%5D");
  if (!versions[0]) throw new Error("Совместимая Fabric API для Minecraft 1.21.11 не найдена.");
  await installModrinthVersion(versions[0].id);
}
function profileRootName(version, loader) {
  return `orchestra-${version}-${loader}`.replace(/[^0-9A-Za-z._-]/g, "_");
}
function profileModsDir(version, loader) {
  // EML-Lib sanitizes root names before creating the instance folder:
  // every non-alphanumeric character becomes "_" and the result is lowercase.
  // Match that exact rule or the client JAR ends up in a different, unused folder.
  const emlRootName = profileRootName(version, loader)
    .replace(/[^a-z0-9]/gi, "_")
    .toLowerCase();
  return path.join(app.getPath("appData"), "." + emlRootName, "mods");
}
async function resolveLoader(version, loader) {
  if (loader === "vanilla") return null;
  if (loader === "fabric") {
    const response = await fetch("https://meta.fabricmc.net/v2/versions/loader/" + encodeURIComponent(version), { signal: AbortSignal.timeout(15000) });
    if (!response.ok) throw new Error("Для Minecraft " + version + " не удалось получить Fabric Loader.");
    const items = await response.json();
    const found = items.find(item => item.loader?.stable) || items[0];
    if (!found?.loader?.version) throw new Error("Fabric пока не поддерживает Minecraft " + version + ".");
    return { loader: "fabric", version: found.loader.version };
  }
  if (loader === "forge") {
    const response = await fetch("https://files.minecraftforge.net/net/minecraftforge/forge/promotions_slim.json", { signal: AbortSignal.timeout(15000) });
    if (!response.ok) throw new Error("Не удалось получить каталог Forge.");
    const data = await response.json();
    const forgeVersion = data.promos?.[version + "-recommended"] || data.promos?.[version + "-latest"];
    if (!forgeVersion) throw new Error("Для Minecraft " + version + " совместимая сборка Forge не найдена.");
    return { loader: "forge", version: forgeVersion };
  }
  throw new Error("Этот загрузчик пока не поддерживается.");
}
function ensureProfileOrchestraClientMod(version, loader, modsDir) {
  // The current in-game client is built specifically for Minecraft 1.21.1.
  // Never inject it into Vanilla or into a different Minecraft version.
  if (loader !== "fabric" || version !== "1.21.1") return;
  const filename = "ORCHESTRA-Fabric-1.21.1-0.2.7.jar";
  const bundledJar = path.join(__dirname, "assets", filename);
  if (!fs.existsSync(bundledJar)) {
    throw new Error("В этой сборке лаунчера нет внутриигрового GUI для Minecraft 1.21.1. Обнови ORCHESTRA до сборки с Fabric Client.");
  }
  fs.mkdirSync(modsDir, { recursive: true });
  // Remove older ORCHESTRA builds from this instance so Fabric cannot load
  // an outdated duplicate alongside the current client.
  for (const oldName of fs.readdirSync(modsDir)) {
    if (/^ORCHESTRA-Fabric-.*\\.jar$/i.test(oldName) && oldName !== filename) {
      fs.rmSync(path.join(modsDir, oldName), { force: true });
    }
  }
  const target = path.join(modsDir, filename);
  const crypto = require("node:crypto");
  const fileHash = file => crypto.createHash("sha256").update(fs.readFileSync(file)).digest("hex");
  if (!fs.existsSync(target) || fileHash(target) !== fileHash(bundledJar)) {
    fs.copyFileSync(bundledJar, target);
  }
}
async function ensureProfileFabricApi(version, modsDir) {
  fs.mkdirSync(modsDir, { recursive: true });
  const existing = fs.readdirSync(modsDir).some(name => /^fabric-api-.*\.jar$/i.test(name));
  if (existing) return;
  const url = "https://api.modrinth.com/v2/project/P7dR8mSH/version?loaders=%5B%22fabric%22%5D&game_versions=%5B%22" + encodeURIComponent(version) + "%22%5D";
  const versions = await fetchModrinthJson(url);
  const compatible = versions.find(item => item.files?.some(file => file.primary)) || versions[0];
  const file = compatible?.files?.find(item => item.primary) || compatible?.files?.[0];
  if (!file?.url) throw new Error("Для Minecraft " + version + " совместимая Fabric API не найдена.");
  await downloadModFile(file.url, file.filename, file.hashes?.sha512, "sha512", modsDir);
}
ipcMain.handle("minecraft:launch", async (_event, request) => {
  const version = typeof request === "string" ? request : request?.version;
  const loader = typeof request === "object" && request?.loader ? request.loader : "vanilla";
  if (gameStarting || gameRunning) return { ok: false, message: gameRunning ? "Minecraft уже запущена." : "Minecraft уже запускается." };
  if (!account) return { ok: false, message: "Сначала войди через Microsoft." };
  if (typeof version !== "string" || !/^[0-9A-Za-z._-]{1,40}$/.test(version)) return { ok: false, message: "Выбери корректную версию Minecraft." };
  if (!["vanilla", "fabric", "forge"].includes(loader)) return { ok: false, message: "Выбранный загрузчик пока недоступен." };
  gameStarting = true;
  gameRunning = false;
  sendGameStatus("preparing", `Подготавливаем Minecraft ${version} (${loader})…`, 0);
  try {
    const EMLLib = await import("eml-lib");
    const Launcher = EMLLib.Launcher || EMLLib.default?.Launcher;
    if (!Launcher) throw new Error("Не удалось загрузить игровой движок.");
    const profileRoot = profileRootName(version, loader);
    let loaderConfig = await resolveLoader(version, loader);
    sendGameStatus("preparing", loader === "vanilla" ? "Устанавливаем чистую Minecraft…" : "Устанавливаем " + loader.toUpperCase() + "…", 0);
    gameLauncher = new Launcher({
      root: profileRoot,
      account,
      minecraft: { version, ...(loaderConfig ? { loader: loaderConfig } : {}) },
      java: { install: "auto" },
      storage: "shared",
      cleaning: { enabled: false },
      memory: { min: 1024, max: 4096 },
      window: { width: 1280, height: 720, fullscreen: false }
    });
    if (loader === "fabric") {
      // Use EML-Lib's resolved absolute game root instead of reconstructing it.
      // This guarantees the bundled mods are installed into the exact instance
      // directory from which this Launcher object starts Minecraft.
      const modsDir = path.join(gameLauncher.config.root, "mods");
      sendGameStatus("preparing", "Устанавливаем ORCHESTRA Client и Fabric API в активный профиль…", 0);
      await ensureProfileFabricApi(version, modsDir);
      ensureProfileOrchestraClientMod(version, loader, modsDir);
    }
    const steps = {
      launch_compute_download: "Проверяем файлы игры…",
      launch_download: "Скачиваем файлы Minecraft…",
      launch_install_loader: "Устанавливаем игровые компоненты…",
      launch_copy_assets: "Подготавливаем ресурсы…",
      launch_extract_natives: "Подготавливаем библиотеки…",
      launch_check_java: "Проверяем Java…",
      launch_launch: "Запускаем Minecraft…",
      launch_crash: "Minecraft завершила работу с ошибкой."
    };
    for (const [event, detail] of Object.entries(steps)) {
      gameLauncher.on(event, data => {
        let progress = null;
        if (event === "launch_download") {
          const downloaded = Number(data?.downloaded?.amount);
          const total = Number(data?.total?.amount);
          if (Number.isFinite(downloaded) && Number.isFinite(total) && total > 0) progress = Math.max(0, Math.min(100, Math.round(downloaded / total * 100)));
        }
        sendGameStatus(event, detail, progress);
      });
    }
    gameLauncher.on("launch_close", code => {
      gameStarting = false; gameRunning = false; gameLauncher = null;
      sendGameStatus("closed", code === 0 ? "Minecraft закрыта." : `Minecraft завершилась с кодом ${code}.`);
    });
    gameLauncher.on("launch_crash", data => sendGameStatus("error", data?.crashData || "Minecraft завершилась с ошибкой."));
    gameLauncher.on("download_error", data => sendGameStatus("error", data?.message || "Не удалось скачать файл игры."));
    const activeLauncher = gameLauncher;
    await activeLauncher.launch();
    if (gameLauncher === activeLauncher) {
      gameStarting = false; gameRunning = true;
      sendGameStatus("launched", "Minecraft запущена.");
    }
    return { ok: true };
  } catch (error) {
    gameStarting = false; gameRunning = false; gameLauncher = null;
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
  curseForgeApiKey = loadCurseForgeKey();
  createWindow();
  setupUpdater();
  app.on("activate", () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
});
app.on("window-all-closed", () => { if (process.platform !== "darwin") app.quit(); });
