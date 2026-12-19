document.addEventListener('DOMContentLoaded', () => {
  // Scroll reveal via IntersectionObserver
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

  // Copy Obtainium repository URL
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

  // Subtle interactive tilt on phone mockup (desktop only)
  const phone = document.getElementById('phoneTilt');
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
});
