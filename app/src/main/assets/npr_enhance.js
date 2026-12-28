(() => {
  const ensureSponsorStyle = () => {
    let style = document.getElementById('glass-npr-style');
    if (style) return;
    style = document.createElement('style');
    style.id = 'glass-npr-style';
    style.textContent = `
      .ad-wrap,
      .ad-config,
      .ad-config-wrap,
      .ad-standard,
      .ad-banner,
      [id^="ad-desktop"],
      [id^="ad-mobile"],
      [data-ad-config],
      aside[aria-label*="Sponsor" i],
      .bucketwrap.ad {
        display: none !important;
        margin: 0 !important;
        padding: 0 !important;
      }
      /* Keep delayed Tinypass station modal suppressed */
      .tp-modal,
      .tp-backdrop,
      .tp-iframe-wrapper {
        display: none !important;
      }
    `;
    document.head.appendChild(style);
  };

  const hideSponsorBlocks = () => {
    ensureSponsorStyle();
    document.querySelectorAll('div, aside, section, p, span').forEach((el) => {
      if (el.children.length > 0) return;
      const txt = (el.textContent || '').trim();
      if (!/^Sponsor\s+Message$/i.test(txt)) return;
      const container = el.closest('.ad-wrap, .ad-config-wrap, .ad-standard, aside, section') || el.parentElement;
      if (container && !container.querySelector('article') && container !== document.body) {
        container.style.setProperty('display', 'none', 'important');
      }
    });
  };

  const dismissStationModal = () => {
    // Dismiss delayed Piano/Tinypass "Choose your local station" modal while keeping
    // the sticky bottom audio/live-radio player bar and optional Sign In menu intact.
    document.querySelectorAll('.tp-modal, .tp-backdrop, .tp-iframe-wrapper').forEach((el) => {
      el.style.setProperty('display', 'none', 'important');
    });
    if (document.body) {
      document.body.classList.remove('tp-modal-open');
      document.body.style.removeProperty('overflow');
    }
    document.querySelectorAll('[inert]').forEach((el) => {
      el.removeAttribute('inert');
    });
  };

  const reportHorizontalZones = () => {
    try {
      if (!window.GlassBridge || typeof window.GlassBridge.setHorizontalZones !== 'function') return;
      const dpr = window.devicePixelRatio || 1;
      const zones = [];
      document.querySelectorAll('div, nav, ul, section').forEach((el) => {
        const cs = window.getComputedStyle(el);
        const ox = cs.overflowX;
        if (ox !== 'auto' && ox !== 'scroll' && ox !== 'overlay') return;
        if (el.scrollWidth <= el.clientWidth + 4) return;
        if (el.scrollLeft + el.clientWidth >= el.scrollWidth - 4) return;
        const r = el.getBoundingClientRect();
        if (r.height < 24 || r.width < 100 || r.bottom <= 0 || r.top >= window.innerHeight) return;
        zones.push([Math.round(r.top * dpr), Math.round(r.bottom * dpr)]);
      });
      window.GlassBridge.setHorizontalZones(JSON.stringify(zones));
    } catch (_) {}
  };

  const run = () => {
    dismissStationModal();
    hideSponsorBlocks();
    reportHorizontalZones();
  };

  run();
  if (!window.__glassNprObserver && document.body) {
    let t;
    const schedule = () => {
      clearTimeout(t);
      t = setTimeout(run, 120);
    };
    window.__glassNprObserver = new MutationObserver(schedule);
    window.__glassNprObserver.observe(document.body, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['inert', 'class']
    });
    window.addEventListener('scroll', schedule, { passive: true, capture: true });
    window.addEventListener('resize', schedule, { passive: true });
  }
})();
