(function () {
  if (window.__htmlStudioInstalled) return;
  window.__htmlStudioInstalled = true;
  var selected = null;
  var previousOutline = "";

  function reportSelection(element) {
    var style = window.getComputedStyle(element);
    var info = {
      tag: element.tagName.toLowerCase(),
      text: (element.innerText || element.textContent || "").trim().slice(0, 120),
      color: style.color,
      backgroundColor: style.backgroundColor,
      fontSize: style.fontSize,
      borderRadius: style.borderRadius,
      padding: style.padding,
      src: element.tagName === "IMG" ? (element.getAttribute("src") || "") : ""
    };
    if (window.AndroidHtmlStudio && window.AndroidHtmlStudio.onElementSelected) {
      window.AndroidHtmlStudio.onElementSelected(JSON.stringify(info));
    }
  }

  document.addEventListener("click", function (event) {
    var target = event.target;
    if (!target || target.closest("[data-html-studio-ui]")) return;
    event.preventDefault();
    event.stopPropagation();
    if (selected) selected.style.outline = previousOutline;
    selected = target;
    previousOutline = selected.style.outline || "";
    selected.style.outline = "2px solid #7c3aed";
    window.__htmlStudioSelected = selected;
    reportSelection(selected);
  }, true);

  window.HtmlStudioEditor = {
    apply: function (styles) {
      if (!selected) return false;
      Object.keys(styles).forEach(function (key) {
        selected.style[key] = styles[key];
      });
      reportSelection(selected);
      return true;
    },
    setImageSource: function (src) {
      if (!selected || selected.tagName !== "IMG") return false;
      selected.setAttribute("src", src);
      reportSelection(selected);
      return true;
    },
    exportHtml: function () {
      if (selected) selected.style.outline = previousOutline;
      var result = "<!DOCTYPE html>\n" + document.documentElement.outerHTML;
      if (selected) selected.style.outline = "2px solid #7c3aed";
      return result;
    }
  };
})();