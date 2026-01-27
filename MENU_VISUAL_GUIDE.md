# Dynamic User Menu - Visual Guide

## Menu Location & Appearance

```
┌─────────────────────────────────────────────────────────────┐
│  🏭 Quản Lý Kho  │ Trang Chủ | Bảng Điều Khiển | ...    [👤▼]  │
└─────────────────────────────────────────────────────────────┘
                                                  ↑
                                    Click here to open menu
```

## Menu Opened State

```
┌─────────────────────────────────────────────────────────────┐
│  🏭 Quản Lý Kho  │ Trang Chủ | Bảng Điều Khiển | ...    [👤▲]  │
└─────────────────────────────────────────────────────────────┘
                                               ┌─────────────────┐
                                               │  📋 Hồ Sơ ND    │
                                               │  🏭 Kho Của Bạn │
                                               │  📦 Hàng Tồn    │
                                               │  📊 Báo Cáo     │
                                               │  ⚙️ Cài Đặt    │
                                               │  ❓ Trợ Giúp    │
                                               │─────────────────│
                                               │  🚪 Đăng Xuất   │
                                               └─────────────────┘
```

## Interactive Features

### 1. **Hover Effect on Menu Items**
When you hover over a menu item:
- Background turns light gray
- Text shifts slightly to the right
- Left border glows with orange color
- Smooth 0.3s transition

Example:
```
┌─────────────────────────┐
│  📋 Hồ Sơ Người Dùng  │ ← Normal
│░░📦 Quản Lý Hàng Tồn░░│ ← Hovered (gray bg, orange border)
│  📊 Báo Cáo & Thống Kê│ ← Normal
└─────────────────────────┘
```

### 2. **Logout Button Special Styling**
The logout button is highlighted in red:
```
┌─────────────────────────┐
│  ... other items ...    │
│─────────────────────────│ ← Divider line
│  🚪 Đăng Xuất (Red)     │ ← Special red color
└─────────────────────────┘
```

## Color Scheme

| Element | Color | Hex Code |
|---------|-------|----------|
| Primary Text | Dark Navy | #1a3a5f |
| Hover/Active Text | Orange | #ff6600 |
| Background Hover | Light Gray | #f5f5f5 |
| Border | Light Gray | #e0e0e0 |
| Icons | Orange | #ff6600 |
| Logout Text | Red | #e74c3c |
| Logout Hover BG | Light Red | #fadbd8 |

## Animation Timeline

### Opening Menu (300ms)
```
Time 0ms   → 300ms
Opacity:   0 → 1
Transform: -10px → 0px (translateY)
Position:  Hidden → Visible
```

### Button Chevron Rotation
```
Closed: ▼ (pointing down)
Open:   ▲ (pointing up) - rotates 180°
```

## Responsive Behavior

### Desktop (>768px)
- Menu button on far right with full spacing
- Dropdown aligned to the right edge
- Full menu item text visible
- Normal padding and font size

### Tablet (768px - 480px)
- Menu button adjusted with slightly less padding
- Dropdown width reduced to 220px
- Dropdown shifted slightly left (-50px) to fit screen
- Compact spacing

### Mobile (<480px)
- Menu button minimal (just icon)
- Only user icon visible (label hidden)
- Dropdown width further reduced (200px)
- Dropdown aligned to right edge
- Compact text and padding

## Keyboard Navigation

| Key | Action |
|-----|--------|
| Mouse Click | Toggle menu open/close |
| Click Outside | Close menu |
| Esc | Close menu |
| Mouse Hover | Highlight menu items |
| Click Menu Item | Navigate and close menu |

## Accessibility Features

✅ **Semantic HTML**
- Uses proper button and anchor elements
- Proper link hrefs for navigation

✅ **Visual Indicators**
- Color changes on hover/active state
- Border highlight on hover
- Icon changes (chevron rotation)

✅ **Keyboard Support**
- ESC key closes menu
- Tab navigation supported
- Click-outside detection

✅ **Icon Support**
- Font Awesome icons for clarity
- Icons accompany text labels
- No text-only buttons

## Example Menu Item Structure

```html
<a href="/profile" class="dropdown-item">
    <i class="fas fa-user"></i>           <!-- Icon -->
    <span>Hồ Sơ Người Dùng</span>          <!-- Label -->
</a>

<!-- On hover: -->
<!-- Background: #f5f5f5 (light gray) -->
<!-- Border Left: 3px solid #ff6600 (orange) -->
<!-- Text Color: #ff6600 (orange) -->
<!-- Padding Left: 1.5rem (moves right) -->
```

## Browser Compatibility

| Browser | Support | Notes |
|---------|---------|-------|
| Chrome | ✅ Full | Latest version |
| Firefox | ✅ Full | Latest version |
| Safari | ✅ Full | Latest version |
| Edge | ✅ Full | Latest version |
| Mobile Safari | ✅ Full | iOS 12+ |
| Chrome Mobile | ✅ Full | Android 6+ |

## Performance Metrics

- **CSS Animation**: 300ms (smooth without lag)
- **JS Event Listeners**: Minimal DOM manipulation
- **Memory Usage**: ~5KB additional CSS/JS
- **Load Impact**: Negligible (Font Awesome already loaded)

---

## Quick Reference: What Happens When...

| Scenario | Result |
|----------|--------|
| Click menu button | Menu opens with smooth animation |
| Click menu item | Navigation + menu closes |
| Click outside menu | Menu closes immediately |
| Press ESC | Menu closes |
| Hover menu item | Highlight with border & color change |
| Hover logout | Red color + light red background |
| Resize to mobile | Button compresses, dropdown adjusts |
| Open menu + scroll page | Menu stays fixed (sticky navbar) |

---

**Last Updated**: January 27, 2026  
**Version**: 1.0.0
