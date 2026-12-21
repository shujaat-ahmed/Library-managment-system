(function () {
  "use strict";

  // Mobile sidebar drawer controls
  const sidebar = document.getElementById("sidebar");
  const backdrop = document.getElementById("sidebarBackdrop");
  const menuToggle = document.getElementById("mobileMenuBtn");

  function setSidebarOpen(open) {
    if (!sidebar || !backdrop) return;
    sidebar.classList.toggle("open", open);
    backdrop.classList.toggle("open", open);
    if (menuToggle) {
      menuToggle.setAttribute("aria-expanded", String(open));
    }
  }

  if (menuToggle) {
    menuToggle.addEventListener("click", function () {
      const isOpen = sidebar.classList.contains("open");
      setSidebarOpen(!isOpen);
    });
  }

  if (backdrop) {
    backdrop.addEventListener("click", function () {
      setSidebarOpen(false);
    });
  }

  // Dismissible alert banners
  document.querySelectorAll("[data-dismiss-alert]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      const alert = btn.closest(".alert");
      if (alert) {
        alert.remove();
      }
    });
  });

  // Accessible Confirmation Modal for destructive actions
  const modalOverlay = document.getElementById("confirmModal");
  const modalTitle = document.getElementById("confirmModalTitle");
  const modalMessage = document.getElementById("confirmModalMessage");
  const modalConfirmBtn = document.getElementById("confirmModalAction");
  const modalCancelBtn = document.getElementById("confirmModalCancel");
  let pendingForm = null;
  let lastFocused = null;

  function openConfirmModal(form, title, message, confirmText) {
    if (!modalOverlay) {
      if (window.confirm(message)) {
        form.submit();
      }
      return;
    }
    pendingForm = form;
    lastFocused = document.activeElement;
    modalTitle.textContent = title || "Confirm Action";
    modalMessage.textContent = message || "Are you sure you want to proceed?";
    modalConfirmBtn.textContent = confirmText || "Confirm";
    modalOverlay.classList.add("open");
    modalCancelBtn.focus();
  }

  function closeConfirmModal() {
    if (!modalOverlay) return;
    modalOverlay.classList.remove("open");
    pendingForm = null;
    if (lastFocused && typeof lastFocused.focus === "function") {
      lastFocused.focus();
    }
  }

  document.querySelectorAll("form[data-confirm-message]").forEach(function (form) {
    form.addEventListener("submit", function (event) {
      if (form.dataset.confirmed === "true") {
        return;
      }
      event.preventDefault();
      openConfirmModal(
        form,
        form.dataset.confirmTitle || "Please Confirm",
        form.dataset.confirmMessage,
        form.dataset.confirmButton || "Confirm"
      );
    });
  });

  if (modalConfirmBtn) {
    modalConfirmBtn.addEventListener("click", function () {
      if (pendingForm) {
        pendingForm.dataset.confirmed = "true";
        pendingForm.submit();
      }
      closeConfirmModal();
    });
  }

  if (modalCancelBtn) {
    modalCancelBtn.addEventListener("click", closeConfirmModal);
  }

  if (modalOverlay) {
    modalOverlay.addEventListener("click", function (event) {
      if (event.target === modalOverlay) {
        closeConfirmModal();
      }
    });
  }

  // Global Escape key handler
  document.addEventListener("keydown", function (event) {
    if (event.key === "Escape") {
      if (modalOverlay && modalOverlay.classList.contains("open")) {
        closeConfirmModal();
      } else if (sidebar && sidebar.classList.contains("open")) {
        setSidebarOpen(false);
      }
    }
  });

  // Quick demo login credential autofill (on /login page)
  document.querySelectorAll("[data-demo-email]").forEach(function (btn) {
    btn.addEventListener("click", function () {
      const emailInput = document.getElementById("email");
      const passwordInput = document.getElementById("password");
      if (emailInput && passwordInput) {
        emailInput.value = btn.dataset.demoEmail;
        passwordInput.value = btn.dataset.demoPassword;
        emailInput.focus();
        emailInput.closest(".form-group").classList.add("field-filled");
        passwordInput.closest(".form-group").classList.add("field-filled");
        window.setTimeout(function () {
          emailInput.closest(".form-group").classList.remove("field-filled");
          passwordInput.closest(".form-group").classList.remove("field-filled");
        }, 700);
      }
    });
  });

  // Page entrance and in-view reveal effects
  document.documentElement.classList.add("ui-enhanced");
  window.requestAnimationFrame(function () {
    document.body.classList.add("page-ready");
  });

  const revealElements = document.querySelectorAll(
    ".kpi-card, .card, .book-card, .welcome-banner, .login-card, .login-feature, .data-table tbody tr"
  );
  revealElements.forEach(function (element, index) {
    element.classList.add("reveal-item");
    element.style.setProperty("--reveal-delay", String(Math.min(index * 45, 360)) + "ms");
  });

  if ("IntersectionObserver" in window) {
    const revealObserver = new IntersectionObserver(function (entries, observer) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add("revealed");
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.08, rootMargin: "0px 0px -24px" });
    revealElements.forEach(function (element) {
      revealObserver.observe(element);
    });
  } else {
    revealElements.forEach(function (element) {
      element.classList.add("revealed");
    });
  }

  // Animate numeric KPI values once they enter the viewport
  const kpiValues = document.querySelectorAll(".kpi-value");
  function animateValue(element) {
    if (element.dataset.animated === "true") return;
    const original = element.textContent.trim();
    const value = Number(original.replace(/[^0-9]/g, ""));
    if (!Number.isFinite(value) || value === 0) return;
    element.dataset.animated = "true";
    const duration = 1800;
    const started = performance.now();
    function update(now) {
      const progress = Math.min((now - started) / duration, 1);
      const eased = 1 - Math.pow(1 - progress, 3);
      element.textContent = String(Math.round(value * eased));
      if (progress < 1) {
        window.requestAnimationFrame(update);
      } else {
        element.textContent = original;
      }
    }
    window.requestAnimationFrame(update);
  }

  if ("IntersectionObserver" in window) {
    const counterObserver = new IntersectionObserver(function (entries, observer) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          animateValue(entry.target);
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.5 });
    kpiValues.forEach(function (element) {
      counterObserver.observe(element);
    });
  } else {
    kpiValues.forEach(animateValue);
  }

  // Button press feedback for mouse and touch
  document.querySelectorAll(".btn").forEach(function (button) {
    button.addEventListener("pointerdown", function () {
      button.classList.add("is-pressed");
    });
    ["pointerup", "pointerleave", "pointercancel"].forEach(function (eventName) {
      button.addEventListener(eventName, function () {
        button.classList.remove("is-pressed");
      });
    });
  });

  // Accessible modal focus trap
  if (modalOverlay) {
    modalOverlay.addEventListener("keydown", function (event) {
      if (event.key !== "Tab" || !modalOverlay.classList.contains("open")) return;
      const focusable = Array.prototype.slice.call(
        modalOverlay.querySelectorAll("button:not([disabled]), [href], input:not([disabled])")
      );
      if (!focusable.length) return;
      const first = focusable[0];
      const last = focusable[focusable.length - 1];
      if (event.shiftKey && document.activeElement === first) {
        event.preventDefault();
        last.focus();
      } else if (!event.shiftKey && document.activeElement === last) {
        event.preventDefault();
        first.focus();
      }
    });
  }
})();
