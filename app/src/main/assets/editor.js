(function () {
  if (window.__htmlStudioInstalled) return;
  window.__htmlStudioInstalled = true;
  var selected = null;
  var previousOutline = null;
  document.addEventListener("click", function (event) {
    var target = event.target;
    if (!target || target.closest("[data-html-studio-ui]")) return;
    event.preventDefault();
    event.stopPropagation();
    if (selected && previousOutline !== null) selected.style.outline = previousOutline;
    selected = target;
    previousOutline = selected.style.outline;
    selected.style.outline = "2px solid #7c3aed";
    window.__htmlStudioSelected = selected;
    var style = window.getComputedStyle(selected);
    var info = {
      tag: selected.tagName.toLowerCase(),
      text: (selected.innerText || selected.textContent || "").trim().slice(0, 120),
      color: style.color,
      backgroundColor: style.backgroundColor,
      fontSize: style.fontSize
    };
    if (window.AndroidHtmlStudio && window.AndroidHtmlStudio.onElementSelected) {
      window.AndroidHtmlStudio.onElementSelected(JSON.stringify(info));
    }
  }, true);
})();