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

if (window.orchestra) document.title = window.orchestra.appName;
