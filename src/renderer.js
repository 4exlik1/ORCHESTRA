const navButtons = document.querySelectorAll("[data-page]");
const pages = document.querySelectorAll(".page");
const pageName = document.getElementById("page-name");

function showPage(name) {
  pages.forEach(page => page.classList.toggle("active", page.id === `page-${name}`));
  navButtons.forEach(button => button.classList.toggle("active", button.dataset.page === name));
  const names = { home: "Главная", instances: "Сборки", settings: "Настройки" };
  pageName.textContent = names[name] || names.home;
}

navButtons.forEach(button => {
  button.addEventListener("click", () => showPage(button.dataset.page));
});

document.getElementById("open-instances").addEventListener("click", () => showPage("instances"));
document.getElementById("select-instance").addEventListener("click", () => showPage("settings"));

const versionSelect = document.getElementById("version-select");
const versionValue = document.getElementById("version-value");
const savedVersion = localStorage.getItem("orchestra.minecraftVersion");
if (savedVersion && [...versionSelect.options].some(option => option.value === savedVersion)) {
  versionSelect.value = savedVersion;
}
versionValue.textContent = versionSelect.value;
versionSelect.addEventListener("change", () => {
  versionValue.textContent = versionSelect.value;
  localStorage.setItem("orchestra.minecraftVersion", versionSelect.value);
});

const legacyPathLabel = document.getElementById("legacy-path-label");
const updateStatus = document.getElementById("update-status");

async function refreshLegacyPath() {
  if (!window.orchestra?.legacy) return;
  const savedPath = await window.orchestra.legacy.getPath();
  legacyPathLabel.textContent = savedPath || "Путь к лаунчеру не выбран.";
}

document.getElementById("choose-legacy").addEventListener("click", async () => {
  const result = await window.orchestra.legacy.choosePath();
  if (!result.canceled) {
    legacyPathLabel.textContent = result.path;
  }
});

document.getElementById("launch-legacy").addEventListener("click", async () => {
  const result = await window.orchestra.legacy.launch(versionSelect.value);
  if (!result.ok) {
    updateStatus.textContent = result.message;
    showPage("settings");
  }
});

document.getElementById("check-updates").addEventListener("click", async () => {
  updateStatus.textContent = "Проверяем обновления…";
  const result = await window.orchestra.updater.check();
  if (!result.ok) updateStatus.textContent = result.message;
});

window.orchestra?.updater?.onStatus(({ status, detail }) => {
  updateStatus.textContent = detail || status;
});

refreshLegacyPath();
if (window.orchestra) document.title = window.orchestra.appName;
