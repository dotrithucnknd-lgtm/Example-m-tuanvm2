document.addEventListener('DOMContentLoaded', () => {

    /* =====================================================
       SMOOTH SCROLL (anchor #)
    ===================================================== */
    document.querySelectorAll('a[href^="#"]').forEach(anchor => {
        anchor.addEventListener('click', function (e) {
            const target = document.querySelector(this.getAttribute('href'));
            if (target) {
                e.preventDefault();
                target.scrollIntoView({
                    behavior: 'smooth',
                    block: 'start'
                });
            }
        });
    });

    /* =====================================================
       NAVBAR SHADOW ON SCROLL
    ===================================================== */
    const navbar = document.querySelector('.navbar');
    if (navbar) {
        window.addEventListener('scroll', () => {
            navbar.style.boxShadow = window.scrollY > 0
                ? '0 2px 10px rgba(0,0,0,0.15)'
                : '0 2px 8px rgba(0,0,0,0.08)';
        });
    }

    /* =====================================================
       USER MENU DROPDOWN (THE NÚT BỊ LỖI)
       CSS dùng:
       - .user-menu-wrapper
       - .user-menu-btn
       - .user-dropdown
    ===================================================== */
    const userWrapper = document.querySelector('.user-menu-wrapper');
    const userBtn = document.querySelector('.user-menu-btn');
    const userDropdown = document.querySelector('.user-dropdown');

    if (userWrapper && userBtn && userDropdown) {

        userBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            userBtn.classList.toggle('active');
            userDropdown.classList.toggle('show');
        });

        // Click ra ngoài → đóng
        document.addEventListener('click', (e) => {
            if (!e.target.closest('.user-menu-wrapper')) {
                userBtn.classList.remove('active');
                userDropdown.classList.remove('show');
            }
        });

        // ESC → đóng
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                userBtn.classList.remove('active');
                userDropdown.classList.remove('show');
            }
        });
    }

    /* =====================================================
       STATS COUNTER (KHỚP .stat-card / .stat-number)
    ===================================================== */
    const statNumbers = document.querySelectorAll('.stat-card h3');

    const statObserver = new IntersectionObserver(entries => {
        entries.forEach(entry => {
            if (entry.isIntersecting && !entry.target.dataset.done) {
                const el = entry.target;
                const text = el.innerText.trim();
                const match = text.match(/(\d+)(.*)/);

                if (!match) return;

                const target = parseInt(match[1], 10);
                const suffix = match[2];
                let current = 0;

                const step = Math.ceil(target / 40);

                const timer = setInterval(() => {
                    current += step;
                    if (current >= target) {
                        el.innerText = target + suffix;
                        clearInterval(timer);
                    } else {
                        el.innerText = current + suffix;
                    }
                }, 30);

                el.dataset.done = 'true';
            }
        });
    }, { threshold: 0.5 });

    statNumbers.forEach(el => statObserver.observe(el));

    /* =====================================================
       FADE IN FEATURE CARD
       CSS: .feature-card
    ===================================================== */
    const featureCards = document.querySelectorAll('.feature-card');

    const fadeObserver = new IntersectionObserver(entries => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                entry.target.style.opacity = '1';
                entry.target.style.transform = 'translateY(0)';
                fadeObserver.unobserve(entry.target);
            }
        });
    }, { threshold: 0.2 });

    featureCards.forEach(card => {
        card.style.opacity = '0';
        card.style.transform = 'translateY(20px)';
        card.style.transition = 'all 0.6s ease';
        fadeObserver.observe(card);
    });

    /* =====================================================
       DEBUG
    ===================================================== */
    console.log('%c✅ JS Loaded – Header & User Menu OK',
        'color:#27ae60;font-weight:bold;');
});
