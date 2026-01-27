# Dynamic User Menu Dropdown - Documentation

## Overview
A dynamic dropdown menu has been added to the navigation bar on the right side next to the logo. The menu appears with a smooth animation when clicked and contains 6 useful options plus a logout button.

## Features Implemented

### 1. **Menu Button** 
- Located on the right side of the navigation bar
- Shows a user icon with a chevron that rotates when menu is open
- Responsive design - adjusts for mobile and tablet screens
- Hover effects with smooth transitions

### 2. **Dropdown Menu Items**
The menu contains 6 main options plus a divider and logout button:

| Icon | Option | Link | Description |
|------|--------|------|-------------|
| 👤 | **Hồ Sơ Người Dùng** (User Profile) | `/profile` | View and edit user profile information |
| 🏭 | **Kho Của Bạn** (Your Warehouse) | `/warehouse` | Access your warehouse management |
| 📦 | **Quản Lý Hàng Tồn** (Inventory Management) | `/inventory` | Manage product inventory |
| 📊 | **Báo Cáo & Thống Kê** (Reports & Statistics) | `/reports` | View detailed reports and analytics |
| ⚙️ | **Cài Đặt Hệ Thống** (System Settings) | `/settings` | Configure system preferences |
| ❓ | **Trợ Giúp & Hỗ Trợ** (Help & Support) | `/help` | Access help documentation and support |
| 🚪 | **Đăng Xuất** (Logout) | `/logout` | Sign out of the system |

### 3. **Visual Design**
- **Color Scheme**: Uses the existing primary colors (navy blue #1a3a5f, orange #ff6600)
- **Animations**: Smooth fade-in/out animations with dropdown transitions
- **Icons**: Font Awesome icons (v6.0.0) for visual clarity
- **Hover Effects**: 
  - Items have left border highlight on hover
  - Background changes to light gray
  - Text shifts slightly right with smooth animation
  - Logout button has special red styling

### 4. **Interactivity**
- **Click to Toggle**: Click the menu button to show/hide the dropdown
- **Close on Item Click**: Selecting a menu item automatically closes the menu
- **Close on Outside Click**: Clicking elsewhere closes the dropdown
- **Keyboard Support**: Press ESC key to close the menu
- **Active State**: Menu button shows active state when dropdown is open

## Files Modified

### 1. [home.html](cereal-management/src/main/resources/templates/home.html)
Added the dropdown menu HTML structure after the navbar-menu:
```html
<!-- User Menu Dropdown -->
<div class="user-menu-wrapper">
    <button class="user-menu-btn" id="userMenuBtn">
        <i class="fas fa-user-circle"></i>
        <i class="fas fa-chevron-down"></i>
    </button>
    <div class="user-dropdown" id="userDropdown">
        <!-- Menu items here -->
    </div>
</div>
```

### 2. [style.css](cereal-management/src/main/resources/static/css/style.css)
Added comprehensive CSS styling:
- `.user-menu-wrapper` - Container positioning
- `.user-menu-btn` - Button styling and hover effects
- `.user-dropdown` - Dropdown box with animations
- `.dropdown-item` - Individual menu items with hover effects
- `.dropdown-divider` - Visual separator
- `.logout` - Special styling for logout button
- Responsive media queries for mobile/tablet

### 3. [script.js](cereal-management/src/main/resources/static/js/script.js)
Added JavaScript functionality:
- Click event handlers for menu toggle
- Dropdown open/close logic
- Outside click detection
- ESC key handling
- Smooth animations and transitions

## How to Use

### For Users:
1. Click the **user icon** (👤) with the chevron on the top right of the navigation bar
2. The dropdown menu will appear with 6 options
3. Click any option to navigate to that page
4. The menu automatically closes when you select an item
5. Click elsewhere or press ESC to close the menu

### For Developers:
To customize the menu items, edit the dropdown items in [home.html](cereal-management/src/main/resources/templates/home.html):

```html
<a href="/your-route" class="dropdown-item">
    <i class="fas fa-icon-name"></i>
    <span>Your Label</span>
</a>
```

To change colors, modify the CSS variables in [style.css](cereal-management/src/main/resources/static/css/style.css):
```css
:root {
    --primary-color: #1a3a5f;
    --secondary-color: #ff6600;
    /* ... */
}
```

## Responsive Behavior

- **Desktop (>768px)**: Full menu with all items visible, normal spacing
- **Tablet (480px-768px)**: Adjusted dropdown width, slightly compact spacing
- **Mobile (<480px)**: Menu button takes minimal space, dropdown adjusted for mobile screens, user name hidden to save space

## Browser Compatibility
- Chrome/Edge (Latest)
- Firefox (Latest)
- Safari (Latest)
- Mobile browsers (iOS Safari, Chrome Mobile)

## Accessibility Features
- Keyboard navigation (ESC key to close)
- Font Awesome icons for visual clarity
- Proper semantic HTML
- Color contrast meets WCAG standards
- Active state indicators

## Future Enhancements (Optional)
1. Add user avatar instead of generic icon
2. Add notification badge for unread messages
3. Add keyboard arrow navigation through menu items
4. Add dark mode support
5. Add animation preferences (respect prefers-reduced-motion)
6. Add sub-menus for categories
7. Remember last visited section

## Testing Checklist
- [x] Menu opens/closes on click
- [x] Menu closes when item is clicked
- [x] Menu closes on outside click
- [x] Menu closes on ESC key
- [x] Hover effects work correctly
- [x] Icons display properly
- [x] Responsive on mobile devices
- [x] Animations are smooth
- [x] All links are functional

---
**Version**: 1.0.0  
**Last Updated**: January 27, 2026
