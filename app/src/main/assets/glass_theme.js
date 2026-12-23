(() => {
  const getDesiredTheme = () => (window.__glassDesiredTheme === 'light' ? 'light' : 'dark');

  const ensureDiscoverStyle = () => {
    const desired = getDesiredTheme();
    const isDark = desired === 'dark';
    const bg = isDark ? '#202124' : '#FFFFFF';
    const btnBg = isDark ? '#303134' : '#F1F3F4';
    const btnBorder = isDark ? '#5F6368' : '#DADCE0';
    const btnText = isDark ? '#E8EAED' : '#202124';

    let style = document.getElementById('glass-discover-style');
    if (!style) {
      style = document.createElement('style');
      style.id = 'glass-discover-style';
      document.head.appendChild(style);
    }
    if (style.dataset.theme === desired) return;
    style.dataset.theme = desired;
    style.textContent = `
      :root {
        color-scheme: ${desired} !important;
      }
      html {
        background: ${bg} !important;
        background-color: ${bg} !important;
        margin: 0 !important;
        padding: 0 !important;
        overflow-x: clip !important;
        overflow-y: visible !important;
      }
      body {
        background: ${bg} !important;
        background-color: ${bg} !important;
        margin: 0 !important;
        padding: 0 !important;
        overflow: visible !important;
      }
      header, [role="banner"], footer, #fbar, [role="contentinfo"] {
        display: none !important;
      }
      /* Subtle bottom refresh button matching Google's native theme */
      #glass-discover-refresh {
        display: flex !important;
        align-items: center !important;
        justify-content: center !important;
        gap: 8px !important;
        width: calc(100vw - 32px) !important;
        max-width: calc(100vw - 32px) !important;
        margin: 14px auto 28px auto !important;
        padding: 13px 16px !important;
        border-radius: 999px !important;
        background: ${btnBg} !important;
        border: 1px solid ${btnBorder} !important;
        color: ${btnText} !important;
        font-family: Roboto, system-ui, sans-serif !important;
        font-size: 14px !important;
        font-weight: 500 !important;
        box-sizing: border-box !important;
        cursor: pointer !important;
      }
      #glass-discover-refresh svg {
        width: 20px !important;
        height: 20px !important;
        flex-shrink: 0 !important;
        fill: ${btnText} !important;
      }
    `;
  };

  const syncGoogleNativeTheme = () => {
    const desired = getDesiredTheme();
    const targetParam = desired === 'dark' ? 'cs=2' : 'cs=1';
    const splEl = document.querySelector('#YUIDDb[data-spl], [data-spl*="/setprefs"][data-spl*="cs="]');
    const splUrl = splEl ? (splEl.getAttribute('data-spl') || '') : '';

    if (splUrl) {
      if (splUrl.includes(targetParam)) {
        if (sessionStorage.getItem('__glassThemeTarget') === desired) {
          return false;
        }
        sessionStorage.setItem('__glassThemeTarget', desired);
        window.__glassReadySent = false;
        console.log(`[GlassDiscover] RELOADING theme=${desired}`);
        location.href = splUrl;
        return true;
      }
      // Google already matches the desired theme — clear guard
      sessionStorage.removeItem('__glassThemeTarget');
      return false;
    }

    // Fallback text check if data-spl is absent
    const wantedOffLabel = desired === 'dark' ? /^Dark theme:\s*off$/i : /^Dark theme:\s*on$/i;
    const toggle = Array.from(document.querySelectorAll('a, button, span, div')).find(el => {
      if (el.children.length > 1) return false;
      return wantedOffLabel.test((el.textContent || '').trim());
    });
    if (toggle && sessionStorage.getItem('__glassThemeTarget') !== desired) {
      sessionStorage.setItem('__glassThemeTarget', desired);
      window.__glassReadySent = false;
      console.log(`[GlassDiscover] RELOADING theme=${desired}`);
      toggle.click();
      return true;
    }
    return false;
  };

  const signalReady = () => {
    if (window.__glassReadySent) return;
    window.__glassReadySent = true;
    requestAnimationFrame(() => {
      requestAnimationFrame(() => {
        console.log('[GlassDiscover] READY');
      });
    });
  };

  const findFeedRoot = () => {
    const cards = Array.from(document.querySelectorAll('[data-tweed-card]'));
    const firstTweed = cards.find(c => window.getComputedStyle(c).display !== 'none') || null;
    if (firstTweed && firstTweed.parentElement) {
      return { firstCard: firstTweed, feedList: firstTweed.parentElement, totalCards: cards.length };
    }

    const feedImgs = Array.from(document.querySelectorAll('img')).filter(img => {
      const r = img.getBoundingClientRect();
      return r.width > 150 && r.height > 80;
    });
    if (feedImgs.length === 0) {
      return { firstCard: null, feedList: null, totalCards: cards.length };
    }

    let node = feedImgs[0];
    while (node.parentElement && node.parentElement !== document.body) {
      const bigSibs = Array.from(node.parentElement.children).filter(c => c.getBoundingClientRect().height > 150);
      if (bigSibs.length >= 3) break;
      node = node.parentElement;
    }
    return { firstCard: node, feedList: node.parentElement, totalCards: cards.length };
  };

  const applyDiscoverCleanup = () => {
    // 1. Keep Google's built-in theme synced with user preference (cs=2 dark / cs=1 light)
    if (syncGoogleNativeTheme()) return;

    ensureDiscoverStyle();

    // 2. Hide Google footer ("Dark theme", Settings, Privacy, Terms, etc.)
    document.querySelectorAll('footer, #fbar, [role="contentinfo"]').forEach(el => {
      el.style.setProperty('display', 'none', 'important');
    });

    // 3. Locate the feed list geometrically, hide ONLY the logo/search/tabs above card #1,
    //    and append a matching "Load More Stories" button at the bottom.
    const { firstCard, feedList, totalCards } = findFeedRoot();
    let visibleCount = 0;

    if (firstCard && feedList) {
      visibleCount = Array.from(feedList.children).filter(c =>
        c.id !== 'glass-discover-refresh' &&
        window.getComputedStyle(c).display !== 'none' &&
        c.getBoundingClientRect().height > 80
      ).length;

      // Collapse top spacing above card #1 without touching Google's card styles
      let anc = feedList.parentElement;
      while (anc && anc !== document.documentElement) {
        anc.style.setProperty('padding-top', '0px', 'important');
        anc.style.setProperty('margin-top', '0px', 'important');
        anc.style.setProperty('min-height', '0px', 'important');
        anc = anc.parentElement;
      }

      // Hide promo pills/spacers strictly before firstCard inside feedList
      let prevSibling = firstCard.previousElementSibling;
      while (prevSibling) {
        prevSibling.style.setProperty('display', 'none', 'important');
        prevSibling = prevSibling.previousElementSibling;
      }

      // Hide Google logo, search bar, and top tabs strictly above the first card
      const cutoffY = firstCard.getBoundingClientRect().top + window.scrollY - 4;
      document.querySelectorAll('body *').forEach(el => {
        if (el.tagName === 'STYLE' || el.tagName === 'SCRIPT' || el.tagName === 'LINK') return;
        if (el.contains(firstCard) || el.contains(feedList) || el.closest('[data-tweed-card]') || el.closest('g-bottom-sheet')) return;
        const r = el.getBoundingClientRect();
        if (r.height > 0 && (r.bottom + window.scrollY) <= cutoffY) {
          el.style.setProperty('display', 'none', 'important');
        }
      });

      // Add a matching "Load More Stories" pill at the bottom of the feed
      if (visibleCount >= 2 && !document.getElementById('glass-discover-refresh')) {
        const btn = document.createElement('button');
        btn.id = 'glass-discover-refresh';
        btn.type = 'button';
        btn.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M17.65 6.35A7.95 7.95 0 0 0 12 4a8 8 0 1 0 7.73 10h-2.08A6 6 0 1 1 12 6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"/></svg><span>Load More Stories</span>';
        btn.addEventListener('click', () => {
          const label = btn.querySelector('span');
          if (label) label.textContent = 'Loading more stories…';
          window.__glassReadySent = false;
          console.log('[GlassDiscover] RELOADING');
          window.scrollTo(0, 0);
          setTimeout(() => location.reload(), 40);
        });
        feedList.appendChild(btn);
      }

      if (visibleCount >= 1) {
        signalReady();
      }
    }

    console.log(`[GlassDiscover] mode=discover-${getDesiredTheme()} visible=${visibleCount} totalCards=${totalCards} scrollH=${document.body.scrollHeight}`);
  };

  window.__glassApplyCleanup = applyDiscoverCleanup;
  applyDiscoverCleanup();

  if (!window.__glassObserver) {
    let timeout;
    const schedule = () => {
      clearTimeout(timeout);
      timeout = setTimeout(() => {
        if (window.__glassApplyCleanup) window.__glassApplyCleanup();
      }, 80);
    };
    window.__glassObserver = new MutationObserver(schedule);
    window.__glassObserver.observe(document.body, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ['style', 'class']
    });
    window.addEventListener('scroll', schedule, { passive: true });
    document.addEventListener('load', schedule, true);
  }
})();
