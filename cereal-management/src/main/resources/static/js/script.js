// ==================== SMOOTH SCROLLING ==================== //
document.querySelectorAll('a[href^="#"]').forEach(anchor => {
    anchor.addEventListener('click', function (e) {
        e.preventDefault();
        const target = document.querySelector(this.getAttribute('href'));
        if (target) {
            target.scrollIntoView({
                behavior: 'smooth',
                block: 'start'
            });
        }
    });
});

// ==================== NAVBAR ACTIVE LINK ==================== //
window.addEventListener('scroll', () => {
    const navbar = document.querySelector('.navbar');
    if (window.scrollY > 0) {
        navbar.style.boxShadow = '0 2px 10px rgba(0, 0, 0, 0.15)';
    } else {
        navbar.style.boxShadow = '0 2px 5px rgba(0, 0, 0, 0.1)';
    }
});

// ==================== NUMBER COUNTER ANIMATION ==================== //
function animateCounter(element, target, duration = 2000) {
    const start = 0;
    const increment = target / (duration / 16);
    let current = start;

    const updateCounter = () => {
        current += increment;
        if (current < target) {
            element.textContent = Math.floor(current) + (element.textContent.includes('%') ? '%' : element.textContent.includes('/') ? '' : '');
            requestAnimationFrame(updateCounter);
        } else {
            element.textContent = element.getAttribute('data-value');
        }
    };

    updateCounter();
}

// Trigger counter animation when stats section is visible
const observerOptions = {
    threshold: 0.5
};

const observer = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
        if (entry.isIntersecting && entry.target.classList.contains('stat-card')) {
            const numberElement = entry.target.querySelector('.stat-number');
            if (numberElement && !numberElement.hasAttribute('data-animated')) {
                const targetValue = parseInt(numberElement.textContent);
                numberElement.setAttribute('data-value', numberElement.textContent);
                numberElement.setAttribute('data-animated', 'true');
                
                // Reset text content and animate
                const text = numberElement.textContent;
                numberElement.textContent = '0';
                
                // Extract number and suffix
                const match = text.match(/(\d+)(.*)/);
                if (match) {
                    const number = parseInt(match[1]);
                    const suffix = match[2];
                    
                    let current = 0;
                    const increment = number / 60;
                    
                    const counter = setInterval(() => {
                        current += increment;
                        if (current < number) {
                            numberElement.textContent = Math.floor(current) + suffix;
                        } else {
                            numberElement.textContent = number + suffix;
                            clearInterval(counter);
                        }
                    }, 1000 / 60);
                }
            }
        }
    });
}, observerOptions);

document.querySelectorAll('.stat-card').forEach(card => {
    observer.observe(card);
});

// ==================== FADE IN ANIMATION ON SCROLL ==================== //
const fadeInObserver = new IntersectionObserver((entries) => {
    entries.forEach(entry => {
        if (entry.isIntersecting) {
            entry.target.style.opacity = '1';
            entry.target.style.transform = 'translateY(0)';
            fadeInObserver.unobserve(entry.target);
        }
    });
}, {
    threshold: 0.1
});

document.querySelectorAll('.feature-card').forEach(card => {
    card.style.opacity = '0';
    card.style.transform = 'translateY(20px)';
    card.style.transition = 'opacity 0.6s ease, transform 0.6s ease';
    fadeInObserver.observe(card);
});

// ==================== MOBILE MENU TOGGLE ==================== //
const hamburger = document.querySelector('.hamburger');
const navbarMenu = document.querySelector('.navbar-menu');

if (hamburger) {
    hamburger.addEventListener('click', () => {
        navbarMenu.classList.toggle('active');
        hamburger.classList.toggle('active');
    });
}

// ==================== CLOSE MOBILE MENU ON LINK CLICK ==================== //
document.querySelectorAll('.navbar-menu a').forEach(link => {
    link.addEventListener('click', () => {
        if (navbarMenu) {
            navbarMenu.classList.remove('active');
        }
        if (hamburger) {
            hamburger.classList.remove('active');
        }
    });
});

// ==================== CONSOLE MESSAGE ==================== //
console.log('%c🏢 Chào mừng đến với Hệ Thống Quản Lý Kho!', 'font-size: 16px; color: #2c3e50; font-weight: bold;');
console.log('%cVersión 1.0.0', 'font-size: 12px; color: #3498db;');

// ==================== USER MENU DROPDOWN ==================== //
document.addEventListener('DOMContentLoaded', () => {
    const userMenuBtn = document.getElementById('userMenuBtn');
    const userDropdown = document.getElementById('userDropdown');

    // Toggle dropdown when button is clicked
    if (userMenuBtn) {
        userMenuBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            userMenuBtn.classList.toggle('active');
            userDropdown.classList.toggle('show');
        });
    }

    // Close dropdown when a menu item is clicked
    if (userDropdown) {
        userDropdown.querySelectorAll('.dropdown-item').forEach(item => {
            item.addEventListener('click', () => {
                userMenuBtn.classList.remove('active');
                userDropdown.classList.remove('show');
            });
        });
    }

    // Close dropdown when clicking outside
    document.addEventListener('click', (e) => {
        if (userMenuBtn && userDropdown) {
            if (!e.target.closest('.user-menu-wrapper')) {
                userMenuBtn.classList.remove('active');
                userDropdown.classList.remove('show');
            }
        }
    });

    // Close dropdown on ESC key
    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape' && userDropdown) {
            userMenuBtn.classList.remove('active');
            userDropdown.classList.remove('show');
        }
    });
});
