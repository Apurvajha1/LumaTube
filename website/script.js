document.addEventListener('DOMContentLoaded', () => {
  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const reveals = document.querySelectorAll('.reveal');

  if (prefersReduced || !('IntersectionObserver' in window)) {
    reveals.forEach((el) => el.classList.add('is-visible'));
  } else {
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            entry.target.classList.add('is-visible');
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.14 }
    );
    reveals.forEach((el) => observer.observe(el));
  }

  // Interactive phone preview theme switcher (AMOLED / Obsidian / Light)
  const phone = document.getElementById('phoneTilt');
  const themeBtns = document.querySelectorAll('.theme-btn');
  themeBtns.forEach((btn) => {
    btn.addEventListener('click', () => {
      themeBtns.forEach((b) => b.classList.remove('active'));
      btn.classList.add('active');
      if (phone) phone.setAttribute('data-theme', btn.dataset.theme || 'amoled');
    });
  });

  // Subtle interactive tilt on phone mockup (desktop only)
  if (phone && !prefersReduced && window.matchMedia('(pointer: fine)').matches) {
    phone.addEventListener('mousemove', (event) => {
      const rect = phone.getBoundingClientRect();
      const x = (event.clientX - rect.left) / rect.width - 0.5;
      const y = (event.clientY - rect.top) / rect.height - 0.5;
      phone.style.animation = 'none';
      phone.style.transform = `rotateY(${x * 14}deg) rotateX(${-y * 10}deg)`;
    });
    phone.addEventListener('mouseleave', () => {
      phone.style.transform = '';
      phone.style.animation = '';
    });
  }

  // Copy Obtainium URL
  const copyBtn = document.getElementById('copyObtainiumBtn');
  const feedback = document.getElementById('copyFeedback');
  if (copyBtn && feedback) {
    copyBtn.addEventListener('click', async () => {
      const url = copyBtn.dataset.url || 'https://github.com/Apurvajha1/LumaTube';
      try {
        await navigator.clipboard.writeText(url);
        feedback.textContent = 'Copied! Paste it into Obtainium → Add App.';
      } catch {
        feedback.textContent = `Copy manually: ${url}`;
      }
      setTimeout(() => {
        feedback.textContent = '';
      }, 3600);
    });
  }

  // Live GitHub Releases API fetch
  const badge = document.getElementById('liveVersionBadge');
  const heading = document.getElementById('releaseHeading');
  const notesEl = document.getElementById('releaseNotes');
  const apkButtons = [
    document.getElementById('directApkBtn'),
    document.getElementById('heroApkBtn'),
    document.getElementById('navApkBtn'),
  ].filter(Boolean);

  fetch('https://api.github.com/repos/Apurvajha1/LumaTube/releases/latest', {
    headers: { Accept: 'application/vnd.github+json' },
  })
    .then((r) => (r.ok ? r.json() : null))
    .then((data) => {
      if (!data || !data.tag_name) return;
      const tag = data.tag_name;
      if (badge) badge.textContent = `Open Source · ${tag} · Luma Glass`;
      if (heading) heading.textContent = `Install LumaTube ${tag}`;
      const apk = Array.isArray(data.assets)
        ? data.assets.find((a) => a.name && a.name.endsWith('.apk'))
        : null;
      if (apk && apk.browser_download_url) {
        apkButtons.forEach((btn) => {
          btn.setAttribute('href', apk.browser_download_url);
        });
        const directBtn = document.getElementById('directApkBtn');
        if (directBtn) directBtn.textContent = `Download ${apk.name}`;
      }
      if (notesEl) {
        const cleanBody = String(data.body || '')
          .replace(/[#*`]/g, '')
          .split('\n')
          .map((l) => l.trim())
          .filter(Boolean)
          .slice(0, 2)
          .join(' — ');
        notesEl.textContent = cleanBody || 'Signed release APK published automatically via GitHub Actions.';
      }
    })
    .catch(() => {
      if (notesEl) {
        notesEl.textContent = 'Signed release builds are published automatically by GitHub Actions.';
      }
    });
});
