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

  function restoreOutline() {
    if (selected) selected.style.outline = previousOutline;
  }

  document.addEventListener("click", function (event) {
    var target = event.target;
    if (!target || target.closest("[data-html-studio-ui]")) return;
    event.preventDefault();
    event.stopPropagation();
    restoreOutline();
    selected = target;
    previousOutline = selected.style.outline || "";
    selected.style.outline = "2px solid #7c3aed";
    selected.style.outlineOffset = "2px";
    window.__htmlStudioSelected = selected;
    reportSelection(selected);
  }, true);

  window.HtmlStudioEditor = {
    apply: function (styles) {
      if (!selected) return false;
      Object.keys(styles).forEach(function (key) {
        if (styles[key] !== null && styles[key] !== undefined) {
          selected.style[key] = styles[key];
        }
      });
      reportSelection(selected);
      return true;
    },
    applyShape: function (shape) {
      if (!selected) return false;
      var shapes = {
        rounded: { borderRadius: "18px" },
        pill: { borderRadius: "999px" },
        square: { borderRadius: "0px" },
        soft: { borderRadius: "8px" },
        circle: { borderRadius: "50%" }
      };
      var style = shapes[shape];
      if (!style) return false;
      Object.keys(style).forEach(function (key) { selected.style[key] = style[key]; });
      reportSelection(selected);
      return true;
    },
    applyEffect: function (effect) {
      if (!selected) return false;
      var effects = {
        none: { boxShadow: "none", textShadow: "none", filter: "none" },
        glow: { boxShadow: "0 0 16px currentColor", textShadow: "0 0 10px currentColor" },
        neon: { boxShadow: "0 0 7px currentColor, 0 0 18px currentColor", textShadow: "0 0 5px currentColor, 0 0 12px currentColor" },
        shadow: { boxShadow: "0 5px 16px rgba(0,0,0,.28)", textShadow: "none" },
        gradient: { backgroundImage: "linear-gradient(135deg,#8b5cf6,#ec4899)", color: "#ffffff" },
        glass: { backgroundColor: "rgba(255,255,255,.22)", backdropFilter: "blur(12px)", border: "1px solid rgba(255,255,255,.45)" },
        outline: { backgroundColor: "transparent", border: "2px solid currentColor", boxShadow: "none" }
      };
      var style = effects[effect];
      if (!style) return false;
      Object.keys(style).forEach(function (key) { selected.style[key] = style[key]; });
      reportSelection(selected);
      return true;
    },
    setImageSource: function (src) {
      if (!selected || selected.tagName !== "IMG") return false;
      selected.setAttribute("src", src);
      reportSelection(selected);
      return true;
    },
    clearSelection: function () {
      restoreOutline();
      selected = null;
      window.__htmlStudioSelected = null;
    },
    exportHtml: function () {
      restoreOutline();
      var result = "<!DOCTYPE html>\\n" + document.documentElement.outerHTML;
      if (selected) {
        selected.style.outline = "2px solid #7c3aed";
        selected.style.outlineOffset = "2px";
      }
      return result;
    }
  };
})();