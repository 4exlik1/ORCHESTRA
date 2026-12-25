const navButtons = document.querySelectorAll("[data-page]");
const pages = document.querySelectorAll(".page");
const pageName = document.getElementById("page-name");
const versionList = document.getElementById("version-list");
const versionSearch = document.getElementById("version-search");
const versionFilter = document.getElementById("version-filter");
const versionStatus = document.getElementById("version-status");
const selectedVersionLabel = document.getElementById("version-value");
const latestLabel = document.getElementById("latest-release");
const playButton = document.getElementById("play-game");
const loaderSelect = document.getElementById("loader-select");
const installState = document.getElementById("install-state");
const accountState = document.getElementById("account-state");
const accountDescription = document.getElementById("account-description");
const accountLogin = document.getElementById("account-login");
const accountLogout = document.getElementById("account-logout");
const profileClientVersion = document.getElementById("profile-client-version");
const progressPanel = document.getElementById("launch-progress");
const progressTitle = document.getElementById("launch-status");
const progressDetail = document.getElementById("launch-detail");
const progressPercent = document.getElementById("launch-percent");
const progressBar = document.getElementById("launch-progress-bar");
let allVersions = [];
let selectedVersion = localStorage.getItem("orchestra.minecraftVersion") || "1.21.1";
let selectedLoader = localStorage.getItem("orchestra.minecraftLoader") || "vanilla";
let connected = false;
let launching = false;
let gameRunning = false;

const pageTitles = {home:"Главная",modrinth:"Modrinth",modules:"Модули",hud:"HUD editor",visuals:"Визуалы",instances:"Версии игры",settings:"Настройки"};
function showPage(name) {
  if (!pageTitles[name]) return;
  pages.forEach(page => page.classList.toggle("active", page.id === `page-${name}`));
  navButtons.forEach(button => button.classList.toggle("active", button.dataset.page === name));
  pageName.textContent = pageTitles[name];
  if (name === "modrinth") { loadModrinth(); loadInstalledMods(); }
}
navButtons.forEach(button => button.addEventListener("click", () => showPage(button.dataset.page)));
document.querySelectorAll("[data-page]").forEach(button => button.addEventListener("click", () => showPage(button.dataset.page)));

if (loaderSelect) {
  loaderSelect.value = selectedLoader;
  loaderSelect.addEventListener("change", () => { selectedLoader = loaderSelect.value; localStorage.setItem("orchestra.minecraftLoader", selectedLoader); });
}
function syncPlayButton() {
  playButton.disabled = !connected || !selectedVersion || launching || gameRunning;
  playButton.innerHTML = gameRunning ? 'ИГРА ЗАПУЩЕНА <span>●</span>' : launching ? 'ЗАПУСК… <span>◌</span>' : 'ИГРАТЬ <span>▶</span>';
}
function updateProfileVersion() {
  const appVersion = window.orchestra?.version || "—";
  if (profileClientVersion) profileClientVersion.textContent = `ORCHESTRA v${appVersion} · MC ${selectedVersion || "—"}`;
  const menuClient = document.getElementById("profile-menu-client-version");
  const menuGame = document.getElementById("profile-menu-game-version");
  if (menuClient) menuClient.textContent = "v" + appVersion;
  if (menuGame) menuGame.textContent = selectedVersion || "—";
}
function setAccountState(state) {
  connected = Boolean(state.connected);
  accountState.textContent = connected ? "ПОДКЛЮЧЁН" : "НЕ ПОДКЛЮЧЁН";
  accountState.classList.toggle("connected", connected);
  accountDescription.textContent = connected
    ? `Аккаунт ${state.username || "Minecraft"} подключён. Данные входа хранятся в защищённом хранилище Windows.`
    : "Войди через официальное окно Microsoft. ORCHESTRA не получает и не хранит твой пароль.";
  accountLogin.textContent = connected ? "АККАУНТ ПОДКЛЮЧЁН" : "ВОЙТИ ЧЕРЕЗ MICROSOFT";
  accountLogin.disabled = connected;
  accountLogout.hidden = !connected;
  const avatar = document.getElementById("profile-avatar");
  const profileName = document.querySelector(".profile-copy strong");
  const profileHint = document.querySelector(".profile-copy span");
  const initial = connected ? (state.username || "M").slice(0,1).toUpperCase() : "G";
  if (avatar) {
    avatar.textContent = initial;
    if (connected && state.avatarUrl) {
      const image = document.createElement("img");
      image.alt = "";
      image.referrerPolicy = "no-referrer";
      image.src = state.avatarUrl;
      image.onerror = () => { image.remove(); avatar.textContent = initial; };
      avatar.replaceChildren(image);
    }
  }
  if (profileName) profileName.textContent = connected ? (state.username || "Игрок") : "Гость";
  if (profileHint) profileHint.textContent = connected ? "Microsoft · Minecraft" : "Войди, чтобы играть";
  const menuName = document.getElementById("profile-menu-name");
  const menuStatus = document.getElementById("profile-menu-status");
  const menuAvatar = document.getElementById("profile-avatar-large");
  const accountAction = document.getElementById("profile-account-action");
  const switchAction = document.getElementById("profile-switch-account");
  const logoutAction = document.getElementById("profile-logout");
  if (menuName) menuName.textContent = connected ? (state.username || "Игрок") : "Гость";
  if (menuStatus) menuStatus.textContent = connected ? "● Microsoft · Minecraft подключён" : "○ Не авторизован";
  if (accountAction) accountAction.hidden = connected;
  if (switchAction) switchAction.hidden = !connected;
  if (logoutAction) logoutAction.hidden = !connected;
  if (menuAvatar) {
    menuAvatar.textContent = initial;
    menuAvatar.replaceChildren();
    if (connected && state.avatarUrl) {
      const image = document.createElement("img");
      image.alt = "";
      image.referrerPolicy = "no-referrer";
      image.src = state.avatarUrl;
      image.onerror = () => { image.remove(); menuAvatar.textContent = initial; };
      menuAvatar.append(image);
    }
  }
  updateProfileVersion();
  syncPlayButton();
  const menuClient = document.getElementById("profile-menu-client-version");
  const menuGame = document.getElementById("profile-menu-game-version");
  if (menuClient) menuClient.textContent = "v" + (window.orchestra?.version || "—");
  if (menuGame) menuGame.textContent = selectedVersion || "—";
}
function renderVersions() {
  const query = versionSearch.value.trim().toLowerCase();
  const type = versionFilter.value;
  const filtered = allVersions.filter(version => (!query || version.id.toLowerCase().includes(query)) && (type === "all" || version.type === type));
  versionList.replaceChildren();
  if (!filtered.length) {
    const empty = document.createElement("div"); empty.className = "catalog-empty";
    empty.textContent = "Ничего не найдено. Попробуй изменить запрос."; versionList.append(empty); return;
  }
  for (const version of filtered) {
    const item = document.createElement("article"); item.className = "version-item";
    const info = document.createElement("div"); info.className = "version-item-info";
    const name = document.createElement("strong"); name.textContent = version.id;
    const meta = document.createElement("span"); meta.textContent = version.type === "release" ? "Официальный релиз" : version.type === "snapshot" ? "Снапшот" : version.type === "old_alpha" ? "Старая Alpha-версия" : "Старая Beta-версия";
    info.append(name, meta);
    const action = document.createElement("button");
    action.className = selectedVersion === version.id ? "outline-button selected" : "outline-button";
    action.textContent = selectedVersion === version.id ? "ВЫБРАНА" : "ВЫБРАТЬ";
    action.addEventListener("click", () => {
      selectedVersion = version.id; localStorage.setItem("orchestra.minecraftVersion", selectedVersion);
      selectedVersionLabel.textContent = selectedVersion; installState.textContent = "Будет установлена при запуске";
      updateProfileVersion();
      syncPlayButton(); renderVersions(); showPage("home");
    });
    item.append(info, action); versionList.append(item);
  }
  versionStatus.textContent = `Показано ${filtered.length} из ${allVersions.length} версий`;
}
async function loadVersions(forceRefresh = false) {
  versionStatus.textContent = "Подключаемся к официальному каталогу Mojang…";
  versionList.innerHTML = '<div class="catalog-loading">Загружаем список версий…</div>';
  const result = await window.orchestra.minecraft.listVersions(forceRefresh);
  if (!result.ok) {
    versionStatus.textContent = result.message;
    versionList.innerHTML = '<div class="catalog-empty">Не удалось загрузить каталог. Нажми «Обновить».</div>'; return;
  }
  allVersions = result.versions || [];
  if (!allVersions.some(version => version.id === selectedVersion)) selectedVersion = result.latest?.release || allVersions[0]?.id || "";
  if (selectedVersion) {
    selectedVersionLabel.textContent = selectedVersion; localStorage.setItem("orchestra.minecraftVersion", selectedVersion);
    installState.textContent = "Будет установлена при запуске";
    updateProfileVersion();
  }
  latestLabel.textContent = result.latest?.release || "—";
  versionStatus.textContent = result.cached ? "Каталог загружен из кэша." : "Каталог получен с официального сервера Mojang.";
  syncPlayButton(); renderVersions();
}
versionSearch.addEventListener("input", renderVersions);
versionFilter.addEventListener("change", renderVersions);
document.getElementById("refresh-versions").addEventListener("click", () => { versionSearch.value = ""; loadVersions(true); });

const modsSearchInput = document.getElementById("mods-search");
const modsResults = document.getElementById("mods-results");
const modsStatus = document.getElementById("mods-result-status");
const modsNotice = document.getElementById("mods-notice");
const modsInstalled = document.getElementById("mods-installed");
let modsRequest = 0;
function currentModsProfile() {
  return { version: selectedVersion, loader: selectedLoader };
}
function updateModsProfileLabel() {
  const label = document.getElementById("mods-profile-label");
  if (label) label.textContent = (selectedVersion || "—") + " · " + (selectedLoader || "vanilla").toUpperCase();
}
function renderModrinthResults(items) {
  modsResults.replaceChildren();
  if (!items.length) {
    const empty = document.createElement("div");
    empty.className = "catalog-empty modrinth-empty";
    empty.textContent = "Ничего не найдено для этой версии и загрузчика. Попробуй другой запрос или профиль.";
    modsResults.append(empty);
    return;
  }
  for (const mod of items) {
    const card = document.createElement("article");
    card.className = "modrinth-card";
    const head = document.createElement("div");
    head.className = "modrinth-card-head";
    if (mod.icon && /^https:\/\//i.test(mod.icon)) {
      const icon = document.createElement("img");
      icon.className = "modrinth-icon";
      icon.src = mod.icon;
      icon.alt = "";
      icon.referrerPolicy = "no-referrer";
      icon.onerror = () => { icon.remove(); };
      head.append(icon);
    } else {
      const fallback = document.createElement("div");
      fallback.className = "modrinth-icon modrinth-icon-fallback";
      fallback.textContent = "⬡";
      head.append(fallback);
    }
    const identity = document.createElement("div");
    identity.className = "modrinth-identity";
    const title = document.createElement("h3");
    title.textContent = mod.title || "Без названия";
    const author = document.createElement("span");
    author.textContent = "by " + (mod.author || "Unknown");
    identity.append(title, author);
    head.append(identity);
    const description = document.createElement("p");
    description.className = "modrinth-description";
    description.textContent = mod.description || "Описание отсутствует.";
    const meta = document.createElement("div");
    meta.className = "modrinth-meta";
    const downloads = document.createElement("span");
    downloads.textContent = "↓ " + Number(mod.downloads || 0).toLocaleString("ru-RU");
    const compatible = document.createElement("span");
    compatible.textContent = (selectedVersion || "—") + " · " + selectedLoader.toUpperCase();
    meta.append(downloads, compatible);
    const footer = document.createElement("div");
    footer.className = "modrinth-card-footer";
    const category = document.createElement("span");
    category.className = "modrinth-category";
    category.textContent = (mod.categories || []).filter(x => x !== selectedLoader).slice(0, 2).join(" / ") || "MOD";
    const install = document.createElement("button");
    install.className = "mod-install-button";
    install.textContent = "УСТАНОВИТЬ";
    install.addEventListener("click", async () => {
      install.disabled = true;
      install.textContent = "УСТАНОВКА…";
      modsNotice.textContent = "Скачиваем " + mod.title + " и проверяем обязательные зависимости…";
      const result = await window.orchestra.mods.install({ projectId: mod.id, ...currentModsProfile() });
      modsNotice.textContent = result.message || (result.ok ? "Мод установлен." : "Не удалось установить мод.");
      install.textContent = result.ok ? "УСТАНОВЛЕН" : "ПОВТОРИТЬ";
      install.classList.toggle("installed", result.ok);
      install.disabled = result.ok;
      if (result.ok) await loadInstalledMods();
    });
    footer.append(category, install);
    card.append(head, description, meta, footer);
    modsResults.append(card);
  }
}
async function loadModrinth() {
  updateModsProfileLabel();
  const {version,loader} = currentModsProfile();
  if (!version || !["fabric","forge"].includes(loader)) {
    modsStatus.textContent = "Сначала выбери профиль с Fabric или Forge.";
    modsNotice.textContent = "Vanilla не поддерживает Fabric/Forge-моды. Перейди в «Версии игры» и выбери загрузчик.";
    modsResults.replaceChildren();
    const empty = document.createElement("div");
    empty.className = "catalog-empty modrinth-empty";
    empty.textContent = "Каталог ожидает профиль Fabric или Forge.";
    modsResults.append(empty);
    return;
  }
  const requestId = ++modsRequest;
  modsStatus.textContent = "Подбираем проекты для Minecraft " + version + " · " + loader.toUpperCase() + "…";
  modsNotice.textContent = "Фильтруем каталог по точной версии Minecraft и выбранному загрузчику.";
  modsResults.innerHTML = '<div class="catalog-loading">Загружаем Modrinth…</div>';
  const result = await window.orchestra.mods.search({ query: modsSearchInput.value.trim(), version, loader });
  if (requestId !== modsRequest) return;
  if (!result.ok) {
    modsStatus.textContent = "Ошибка каталога";
    modsNotice.textContent = result.message || "Не удалось подключиться к Modrinth.";
    modsResults.replaceChildren();
    return;
  }
  modsStatus.textContent = (result.total || result.items.length) + " проектов · " + version + " · " + loader.toUpperCase();
  modsNotice.textContent = "Показаны только проекты, для которых Modrinth нашёл совместимые версии.";
  renderModrinthResults(result.items || []);
}
async function loadInstalledMods() {
  if (!modsInstalled) return;
  const profile = currentModsProfile();
  if (!profile.version || !["fabric","forge"].includes(profile.loader)) {
    modsInstalled.textContent = "Для Vanilla нет папки совместимых модов.";
    return;
  }
  modsInstalled.innerHTML = '<div class="catalog-loading">Проверяем файлы выбранного профиля…</div>';
  const result = await window.orchestra.mods.list(profile);
  modsInstalled.replaceChildren();
  if (!result.ok) {
    modsInstalled.textContent = result.message || "Не удалось прочитать папку mods.";
    return;
  }
  if (!result.files.length) {
    const empty = document.createElement("div");
    empty.className = "installed-empty";
    empty.textContent = "В этом профиле пока нет пользовательских модов.";
    modsInstalled.append(empty);
    return;
  }
  for (const file of result.files) {
    const row = document.createElement("div");
    row.className = "installed-mod-row";
    const name = document.createElement("strong");
    name.textContent = file.name;
    const size = document.createElement("span");
    size.textContent = file.size < 1024 * 1024
      ? Math.max(1, Math.round(file.size / 1024)) + " KB"
      : (file.size / (1024 * 1024)).toFixed(1) + " MB";
    row.append(name, size);
    if (file.internal) {
      const tag = document.createElement("span");
      tag.className = "internal-mod-tag";
      tag.textContent = "CORE";
      row.append(tag);
    } else {
      const remove = document.createElement("button");
      remove.className = "remove-mod-button";
      remove.textContent = "УДАЛИТЬ";
      remove.addEventListener("click", async () => {
        remove.disabled = true;
        const response = await window.orchestra.mods.remove({ ...profile, filename: file.name });
        modsNotice.textContent = response.message || (response.ok ? "Мод удалён." : "Не удалось удалить мод.");
        await loadInstalledMods();
      });
      row.append(remove);
    }
    modsInstalled.append(row);
  }
}
async function searchModrinth() { await loadModrinth(); }
document.getElementById("mods-search-button")?.addEventListener("click", searchModrinth);
document.getElementById("mods-refresh")?.addEventListener("click", () => {
  if (modsSearchInput) modsSearchInput.value = "";
  searchModrinth();
});
modsSearchInput?.addEventListener("keydown", event => {
  if (event.key === "Enter") searchModrinth();
});
document.getElementById("mods-open-folder")?.addEventListener("click", async event => {
  const button = event.currentTarget;
  button.disabled = true;
  const result = await window.orchestra.mods.openFolder(currentModsProfile());
  modsNotice.textContent = result.ok ? "Папка активного профиля открыта." : (result.message || "Не удалось открыть папку.");
  button.disabled = false;
});



const profileTrigger = document.getElementById("profile-trigger");
const profilePopover = document.getElementById("profile-popover");
const profileWrap = document.getElementById("profile-wrap");
function closeProfileMenu() {
  if (!profilePopover || !profileTrigger) return;
  profilePopover.hidden = true;
  profileTrigger.setAttribute("aria-expanded", "false");
}
profileTrigger?.addEventListener("click", () => {
  const opening = profilePopover.hidden;
  profilePopover.hidden = !opening;
  profileTrigger.setAttribute("aria-expanded", String(opening));
});
document.addEventListener("pointerdown", event => {
  if (profileWrap && !profileWrap.contains(event.target)) closeProfileMenu();
});
document.addEventListener("keydown", event => {
  if (event.key === "Escape") closeProfileMenu();
});
document.getElementById("profile-account-action")?.addEventListener("click", () => {
  closeProfileMenu();
  accountLogin.click();
});
document.getElementById("profile-logout")?.addEventListener("click", () => {
  closeProfileMenu();
  accountLogout.click();
});
document.getElementById("profile-switch-account")?.addEventListener("click", async () => {
  closeProfileMenu();
  await window.orchestra.account.logout();
  setAccountState({connected:false});
  accountLogin.click();
});

accountLogin.addEventListener("click", async () => {
  accountLogin.disabled = true; accountDescription.textContent = "Открой окно Microsoft и заверши вход там.";
  const result = await window.orchestra.account.login();
  if (!result.ok) accountDescription.textContent = result.message;
  setAccountState(await window.orchestra.account.status());
});
accountLogout.addEventListener("click", async () => { await window.orchestra.account.logout(); setAccountState({connected:false}); });
window.orchestra.account.onStatus(setAccountState);

playButton.addEventListener("click", async () => {
  if (!selectedVersion || !connected || launching || gameRunning) return;
  launching = true; progressPanel.hidden = false;
  progressTitle.textContent = "Подготовка Minecraft…"; progressDetail.textContent = "Проверяем файлы игры и Java.";
  progressPercent.textContent = "0%"; progressBar.style.width = "0%"; syncPlayButton();
  const result = await window.orchestra.minecraft.launch(selectedVersion, selectedLoader);
  if (!result.ok) {
    launching = false; gameRunning = false; progressTitle.textContent = "Не удалось запустить игру";
    progressDetail.textContent = result.message; installState.textContent = "Ошибка запуска"; syncPlayButton();
  }
});
window.orchestra.minecraft.onStatus(({status,detail,progress}) => {
  if (detail) progressDetail.textContent = detail;
  const preparing = ["preparing","launch_download","launch_compute_download","launch_check_java","launch_install_loader","launch_copy_assets","launch_extract_natives","launch_launch","auth"].includes(status);
  if (preparing) {
    progressPanel.hidden = false;
    progressTitle.textContent = status === "launch_launch" ? "Запускаем игру" : "Установка и запуск";
    installState.textContent = "Подготовка…";
  }
  if (Number.isFinite(progress)) { progressPercent.textContent = `${progress}%`; progressBar.style.width = `${progress}%`; }
  if (status === "launched") {
    launching = false; gameRunning = true; installState.textContent = "Игра запущена";
    progressTitle.textContent = "Minecraft запущена"; progressPercent.textContent = "100%"; progressBar.style.width = "100%";
  }
  if (status === "closed") {
    launching = false; gameRunning = false; installState.textContent = "Игра закрыта";
    progressTitle.textContent = "Minecraft закрыта"; progressPercent.textContent = "—"; progressBar.style.width = "0%";
  }
  if (status === "error") {
    launching = false; gameRunning = false; installState.textContent = "Ошибка запуска";
    progressTitle.textContent = "Возникла ошибка";
  }
  syncPlayButton();
});

const settingInputs = document.querySelectorAll("[data-setting]");
function readSetting(key) { try { return JSON.parse(localStorage.getItem("orchestra.setting."+key)); } catch { return null; } }
function writeSetting(key,value) { localStorage.setItem("orchestra.setting."+key,JSON.stringify(value)); }
settingInputs.forEach(input => {
  const key = input.dataset.setting; const saved = readSetting(key);
  if (saved !== null) input.checked = Boolean(saved);
  input.addEventListener("change", () => { writeSetting(key,input.checked); applyVisualSettings(); });
});
function applyVisualSettings() {
  const compact = readSetting("settings.compact");
  const animations = readSetting("settings.animations");
  document.body.classList.toggle("compact-ui",compact === true);
  document.body.classList.toggle("reduced-ui-motion",animations === false);
  for (const id of ["keystrokes","coordinates","fps","watermark"]) {
    const input = document.querySelector(`[data-setting="hud.${id}"]`);
    const el = document.getElementById("hud-"+id);
    if (input && el) el.hidden = !input.checked;
  }
  const glow = readSetting("visual.glow");
  document.body.classList.toggle("no-neon-glow",glow === false);
}
applyVisualSettings();

const moduleSearch = document.getElementById("module-search");
const moduleCategory = document.getElementById("module-category");
function filterModules() {
  const q = moduleSearch.value.trim().toLowerCase(); const category = moduleCategory.value;
  document.querySelectorAll(".module-card").forEach(card => {
    card.hidden = !(card.dataset.module.includes(q) && (category === "all" || card.dataset.category === category));
  });
}
moduleSearch.addEventListener("input",filterModules); moduleCategory.addEventListener("change",filterModules);

document.getElementById("reset-settings").addEventListener("click",() => {
  for (const input of settingInputs) {
    localStorage.removeItem("orchestra.setting."+input.dataset.setting);
    input.checked = input.defaultChecked;
  }
  applyVisualSettings();
});
const archiveButton = document.getElementById("open-version-archive");
const archiveStatus = document.getElementById("version-archive-status");
if (archiveButton && window.orchestra?.mods) {
  archiveButton.addEventListener("click", async () => {
    archiveButton.disabled = true;
    if (archiveStatus) archiveStatus.textContent = "Открываем архив прошлых версий…";
    const result = await window.orchestra.mods.openArchive();
    if (archiveStatus) archiveStatus.textContent = result.ok
      ? "Папка архива открыта. Старые JAR можно удалить вручную."
      : (result.message || "Не удалось открыть папку архива.");
    archiveButton.disabled = false;
  });
}
const updateStatus = document.getElementById("update-status");
const updateButton = document.getElementById("check-updates");
if (updateButton && window.orchestra?.updater) {
  updateButton.addEventListener("click", async () => {
    updateButton.disabled = true; updateStatus.textContent = "Проверяем обновления…";
    const result = await window.orchestra.updater.check();
    if (!result.ok) updateStatus.textContent = result.message;
    updateButton.disabled = false;
  });
  window.orchestra.updater.onStatus(({status,detail}) => { updateStatus.textContent = detail || status; });
}
(async () => {
  if (window.orchestra) {
    document.title = window.orchestra.appName;
    const appVersionLabel = document.getElementById("app-version-label");
    if (appVersionLabel) appVersionLabel.textContent = `v${window.orchestra.version} · FABRIC CLIENT`;
  }
  setAccountState(await window.orchestra.account.status());
  await loadVersions();
})();


// Soft synthesized UI sounds. Audio starts only after the user interacts with the app.
let orchestraAudio = null;
let lastHoverSound = 0;
function playUiTone(kind="hover") {
  if (localStorage.getItem("orchestra.setting.settings.sounds")==="false") return;
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    orchestraAudio ||= new AudioCtx();
    if (orchestraAudio.state==="suspended") orchestraAudio.resume();
    const now=orchestraAudio.currentTime;
    const osc=orchestraAudio.createOscillator();
    const gain=orchestraAudio.createGain();
    const filter=orchestraAudio.createBiquadFilter();
    const isClick=kind==="click";
    osc.type="sine";
    osc.frequency.setValueAtTime(isClick?620:480,now);
    osc.frequency.exponentialRampToValueAtTime(isClick?920:660,now+(isClick?.11:.075));
    filter.type="lowpass";filter.frequency.value=1800;
    gain.gain.setValueAtTime(.0001,now);
    gain.gain.exponentialRampToValueAtTime(isClick?.035:.018,now+.012);
    gain.gain.exponentialRampToValueAtTime(.0001,now+(isClick?.16:.11));
    osc.connect(filter);filter.connect(gain);gain.connect(orchestraAudio.destination);
    osc.start(now);osc.stop(now+(isClick?.17:.12));
  } catch {}
}
document.addEventListener("pointerover",event=>{
  const target=event.target.closest("button,.nav-item,.module-card,.visual-card");
  if(!target||target.contains(event.relatedTarget))return;
  const now=performance.now();if(now-lastHoverSound<75)return;lastHoverSound=now;
  playUiTone("hover");
});
document.addEventListener("click",event=>{
  if(event.target.closest("button,.nav-item,.module-card,.visual-card"))playUiTone("click");
});
