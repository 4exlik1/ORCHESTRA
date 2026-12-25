const navButtons = document.querySelectorAll("[data-page]");
const pages = document.querySelectorAll(".page");
const pageName = document.getElementById("page-name");
const versionList = document.getElementById("version-list");
const versionSearch = document.getElementById("version-search");
const versionFilter = document.getElementById("version-filter");
const versionStatus = document.getElementById("version-status");
const selectedVersionLabel = document.getElementById("version-value");
const latestLabel = document.getElementById("latest-release");
let allVersions = [];
let selectedVersion = localStorage.getItem("orchestra.minecraftVersion") || "";

function showPage(name) {
  pages.forEach(page => page.classList.toggle("active", page.id === `page-${name}`));
  navButtons.forEach(button => button.classList.toggle("active", button.dataset.page === name));
  const names = { home: "Главная", instances: "Версии Minecraft", settings: "Настройки" };
  pageName.textContent = names[name] || names.home;
}
navButtons.forEach(button => button.addEventListener("click", () => showPage(button.dataset.page)));
document.getElementById("open-instances").addEventListener("click", () => showPage("instances"));

function renderVersions() {
  const query = versionSearch.value.trim().toLowerCase();
  const type = versionFilter.value;
  const filtered = allVersions.filter(version =>
    (!query || version.id.toLowerCase().includes(query)) &&
    (type === "all" || version.type === type)
  );
  versionList.replaceChildren();

  if (!filtered.length) {
    const empty = document.createElement("div");
    empty.className = "catalog-empty";
    empty.textContent = "Ничего не найдено. Попробуй изменить запрос.";
    versionList.append(empty);
    return;
  }

  for (const version of filtered) {
    const item = document.createElement("article");
    item.className = "version-item";
    const info = document.createElement("div");
    info.className = "version-item-info";
    const name = document.createElement("strong");
    name.textContent = version.id;
    const meta = document.createElement("span");
    meta.textContent = version.type === "release" ? "Официальный релиз" : "Снапшот";
    info.append(name, meta);

    const action = document.createElement("button");
    action.className = selectedVersion === version.id ? "outline-button selected" : "outline-button";
    action.textContent = selectedVersion === version.id ? "ВЫБРАНА" : "ВЫБРАТЬ";
    action.addEventListener("click", () => {
      selectedVersion = version.id;
      localStorage.setItem("orchestra.minecraftVersion", selectedVersion);
      selectedVersionLabel.textContent = selectedVersion;
      renderVersions();
    });
    item.append(info, action);
    versionList.append(item);
  }
  versionStatus.textContent = `Показано ${filtered.length} из ${allVersions.length} версий`;
}

async function loadVersions(forceRefresh = false) {
  versionStatus.textContent = "Подключаемся к официальному каталогу Mojang…";
  versionList.innerHTML = '<div class="catalog-loading">Загружаем список версий…</div>';
  const result = await window.orchestra.minecraft.listVersions(forceRefresh);
  if (!result.ok) {
    versionStatus.textContent = result.message;
    versionList.innerHTML = '<div class="catalog-empty">Не удалось загрузить каталог. Нажми «Обновить».</div>';
    return;
  }
  allVersions = result.versions;
  if (!selectedVersion && result.latest?.release) selectedVersion = result.latest.release;
  if (selectedVersion) {
    selectedVersionLabel.textContent = selectedVersion;
    localStorage.setItem("orchestra.minecraftVersion", selectedVersion);
  }
  latestLabel.textContent = result.latest?.release || "—";
  versionStatus.textContent = result.cached ? "Каталог загружен из кэша." : "Каталог получен с официального сервера Mojang.";
  renderVersions();
}

versionSearch.addEventListener("input", renderVersions);
versionFilter.addEventListener("change", renderVersions);
document.getElementById("refresh-versions").addEventListener("click", () => {
  versionSearch.value = "";
  loadVersions(true);
});

const updateStatus = document.getElementById("update-status");
const updateButton = document.getElementById("check-updates");

if (updateButton && window.orchestra?.updater) {
  updateButton.addEventListener("click", async () => {
    updateButton.disabled = true;
    updateStatus.textContent = "Проверяем обновления…";
    const result = await window.orchestra.updater.check();
    if (!result.ok) updateStatus.textContent = result.message;
    updateButton.disabled = false;
  });

  window.orchestra.updater.onStatus(({ status, detail }) => {
    updateStatus.textContent = detail || status;
  });
}

if (window.orchestra) document.title = window.orchestra.appName;
loadVersions();
