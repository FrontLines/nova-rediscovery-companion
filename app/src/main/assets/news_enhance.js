(() => {
  const reportHorizontalZones = () => {
    try {
      if (!window.GlassBridge || typeof window.GlassBridge.setHorizontalZones !== 'function') return;
      const dpr = window.devicePixelRatio || 1;
      const zones = [];
      document.querySelectorAll('div, nav, ul, section, c-wiz').forEach((el) => {
        const cs = window.getComputedStyle(el);
        const ox = cs.overflowX;
        if (ox !== 'auto' && ox !== 'scroll' && ox !== 'overlay') return;
        if (el.scrollWidth <= el.clientWidth + 4) return;
        // Skip only if already scrolled all the way to the right edge
        if (el.scrollLeft + el.clientWidth >= el.scrollWidth - 4) return;
        const r = el.getBoundingClientRect();
        if (r.height < 24 || r.width < 100 || r.bottom <= 0 || r.top >= window.innerHeight) return;
        zones.push([Math.round(r.top * dpr), Math.round(r.bottom * dpr)]);
      });
      window.GlassBridge.setHorizontalZones(JSON.stringify(zones));
    } catch (_) {}
  };

  const hideChrome = () => {
    // 1. Hide top Google News header bar (hamburger, logo, search, 9-dot grid, profile)
    document.querySelectorAll('header, [role="banner"]').forEach((el) => {
      el.style.setProperty('display', 'none', 'important');
    });

    // Snap the fixed category tabs bar (For you | Headlines | Local...) cleanly to top: 0
    document.querySelectorAll('div, nav, c-wiz').forEach((el) => {
      const cs = window.getComputedStyle(el);
      if (cs.position !== 'fixed') return;
      const topVal = parseFloat(cs.top);
      if (!Number.isNaN(topVal) && topVal >= 48 && topVal <= 68 && el.getBoundingClientRect().height < 80) {
        el.style.setProperty('top', '0px', 'important');
      }
    });

    // Collapse the 56px reserved header offset on body / root wrapper so stories sit flush under tabs
    if (document.body) {
      let style = document.getElementById('glass-news-chrome-style');
      if (!style) {
        style = document.createElement('style');
        style.id = 'glass-news-chrome-style';
        style.textContent = `
          header, [role="banner"], c-wiz.l1yCcb {
            display: none !important;
          }
          body > div[style*="margin-top"], body > div:first-of-type {
            margin-top: 0px !important;
          }
          .gb_qd, .gb_Rd, .gb_8d {
            display: none !important;
          }
          main {
            margin-top: -56px !important;
          }
        `;
        document.head.appendChild(style);
      }
    }

    // 2. Hide fixed bottom nav bar (Home | Following) with geometric fallback
    const known = document.querySelectorAll('c-wiz.l1yCcb');
    known.forEach((el) => {
      el.style.setProperty('display', 'none', 'important');
    });

    if (known.length === 0) {
      document.querySelectorAll('c-wiz, nav, div').forEach((el) => {
        const cs = window.getComputedStyle(el);
        if (cs.position !== 'fixed') return;
        const bottomVal = parseFloat(cs.bottom);
        if (Number.isNaN(bottomVal) || Math.abs(bottomVal) > 4) return;
        const r = el.getBoundingClientRect();
        if (r.width < window.innerWidth * 0.85 || r.height < 40 || r.height > 125) return;
        const txt = (el.innerText || '').trim();
        if (txt.length > 0 && txt.length < 40 && el.querySelectorAll('a, button, [role="tab"]').length >= 2) {
          el.style.setProperty('display', 'none', 'important');
        }
      });
    }

    if (document.body) {
      const pb = parseFloat(window.getComputedStyle(document.body).paddingBottom) || 0;
      if (pb > 24) {
        document.body.style.setProperty('padding-bottom', '12px', 'important');
      }
    }
  };

  const run = () => {
    hideChrome();
    reportHorizontalZones();
  };

  run();
  if (!window.__glassNewsObserver && document.body) {
    let t;
    const schedule = () => {
      clearTimeout(t);
      t = setTimeout(run, 100);
    };
    window.__glassNewsObserver = new MutationObserver(schedule);
    window.__glassNewsObserver.observe(document.body, { childList: true, subtree: true });
    window.addEventListener('scroll', schedule, { passive: true, capture: true });
    window.addEventListener('resize', schedule, { passive: true });
  }
})();
