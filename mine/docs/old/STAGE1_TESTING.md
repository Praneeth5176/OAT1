# 🧪 Stage 1 Testing & Verification Checklist

## 🚀 Step 1: Start the Frontend

### Option A: Quick Start (Recommended)
```bash
cd /home/ganji.praneeth/Downloads/demo
npm install        # First time only
npm run dev        # Starts on http://localhost:3000
```

### Option B: Check if Node.js is installed
```bash
node --version     # Should be v20.x or higher
npm --version      # Should be v10.x or higher
```

---

## ✅ Step 2: Test Login Page

### Visual Check
- [ ] Page loads at `http://localhost:3000`
- [ ] Displays "PKI & KMS Portal" title
- [ ] Shows "Automotive OTA Security Management" subtitle
- [ ] Has professional purple gradient background

### Form Elements
- [ ] **Organization dropdown** visible with options:
  - OEM-A (HISOL)
  - OEM-B
  - OEM-C
- [ ] **Email input field** with placeholder "admin@example.com"
- [ ] **Password input field** with placeholder "••••••••"
- [ ] **Login button** with gradient styling

### Test Login
1. Select: `Organization: OEM-A`
2. Enter: `Email: admin@example.com`
3. Enter: `Password: password123`
4. Click: **Login** button
5. Verify:
   - [ ] No error messages appear
   - [ ] Page transitions to MFA screen
   - [ ] "Multi-Factor Authentication" header shows

---

## ✅ Step 3: Test MFA Page

### Visual Elements
- [ ] "Multi-Factor Authentication" heading displays
- [ ] "Enter code from authenticator app" text shows
- [ ] **Method dropdown** shows:
  - TOTP (Google Authenticator / Authy)
  - FIDO2 / WebAuthn

### Test MFA Verification
1. Keep method: `TOTP` selected
2. Enter code: `123456` (any 6 digits works in demo)
3. Click: **Verify & Login** button
4. Verify:
   - [ ] No errors appear
   - [ ] Redirects to Dashboard
   - [ ] User successfully logged in

### Test Back Button
1. Click: **Back to Login** button
2. Verify:
   - [ ] Returns to login form
   - [ ] Form fields are empty
   - [ ] Can start over

---

## ✅ Step 4: Test Dashboard Page

### Page Header
- [ ] Title: "Dashboard" displays
- [ ] Subtitle: "Welcome to PKI & KMS Management Portal" shows

### Statistics Cards Section
Verify 4 cards appear with proper styling:

**Card 1: Total Certificates**
- [ ] Icon: 📜
- [ ] Number: 1,250 (or mock number)
- [ ] Label: "Total Certificates"
- [ ] Blue left border

**Card 2: Active Certificates**
- [ ] Icon: ✓
- [ ] Number: 1,200
- [ ] Label: "Active Certificates"
- [ ] Green left border

**Card 3: Revoked Certificates**
- [ ] Icon: ✗
- [ ] Number: 50
- [ ] Label: "Revoked Certificates"
- [ ] Red left border

**Card 4: Pending Approvals**
- [ ] Icon: ⏳
- [ ] Number: 3
- [ ] Label: "Pending Approvals"
- [ ] Orange left border

### System Status Section
- [ ] Title: "System Status" displays
- [ ] Health badge: "Healthy" shows (green)
- [ ] Status items:
  - [ ] Region 1 (AP-South) → ● Online
  - [ ] Region 2 (EU-West) → ● Online
  - [ ] HSM Connectivity → ● Online
  - [ ] OCSP Service → ● Online

### Quick Actions Section
- [ ] Title: "Quick Actions" displays
- [ ] 6 action buttons visible:
  - [ ] "📜 Issue Certificate" (enabled)
  - [ ] "🔄 Renew Certificate" (enabled)
  - [ ] "✗ Revoke Certificate" (disabled - shows "Soon")
  - [ ] "👥 Manage Users" (disabled - shows "Soon")
  - [ ] "🏛️ CA Management" (disabled - shows "Soon")
  - [ ] "📊 View Reports" (disabled - shows "Soon")

### Recent Activity Section
- [ ] Title: "Recent Activity" displays
- [ ] Activity feed shows 4 items:
  - [ ] ✓ Certificate issued (DEVICE-001)
  - [ ] 🔄 Certificate renewed (SERVER-042)
  - [ ] ✗ Certificate revoked (DEVICE-005)
  - [ ] Policy updated (OTA-Client-P256)
- [ ] Timestamps show (e.g., "2 hours ago")
- [ ] Color-coded by type (success, warning, info)

### Documentation Section
- [ ] Title: "Documentation" displays
- [ ] Links visible:
  - [ ] 📄 Getting Started Guide
  - [ ] 🔗 API Documentation
  - [ ] ❓ FAQ

---

## ✅ Step 5: Test Navigation

### Top Navigation Bar (Topbar)
- [ ] Logo: "PKI & KMS" displays on left
- [ ] Menu toggle button (hamburger icon) visible
- [ ] User email: "admin@example.com" shows on right
- [ ] User role: "PKI_ADMIN" shows below email
- [ ] User avatar: Circle with "A" initial displays

### User Dropdown Menu
1. Click on user avatar circle
2. Verify dropdown appears with:
   - [ ] "Profile" option
   - [ ] "Settings" option
   - [ ] "Logout" button (red text)

### Test Logout
1. Click avatar again
2. Click "Logout" button
3. Verify:
   - [ ] Redirects to login page
   - [ ] Form fields are empty
   - [ ] Can log back in

### Sidebar Navigation
- [ ] Sidebar visible on left side (desktop)
- [ ] 7 menu items display:
  - [ ] 📊 Dashboard [Stage 1] - **ENABLED** (highlighted)
  - [ ] 👥 Admin Management [Stage 2] - Disabled "Coming Soon"
  - [ ] 🏛️ CA Management [Stage 3] - Disabled "Coming Soon"
  - [ ] 📜 Certificate Enrollment [Stage 4] - Disabled "Coming Soon"
  - [ ] 🔐 KMS Configuration [Stage 5] - Disabled "Coming Soon"
  - [ ] ✅ Approvals [Stage 6] - Disabled "Coming Soon"
  - [ ] 📈 Reports [Stage 7] - Disabled "Coming Soon"
- [ ] Footer shows version "v1.0.0"
- [ ] Footer shows "Isuzu OTA PKI"

### Test Sidebar Toggle
1. Click hamburger menu icon (☰)
2. Verify:
   - [ ] Sidebar collapses (on desktop)
   - [ ] Main content expands
   - [ ] Click icon again → sidebar expands

---

## ✅ Step 6: Test Responsive Design

### Desktop View (>1024px)
1. Browser window: **Full screen**
2. Verify:
   - [ ] Sidebar fully visible
   - [ ] Main content beside sidebar
   - [ ] All 4 stat cards in one row
   - [ ] Everything properly spaced

### Tablet View (768px - 1024px)
1. Resize browser to **800px width**
2. Press F12 (Developer Tools)
3. Verify:
   - [ ] Layout adjusts
   - [ ] Cards may stack to 2 columns
   - [ ] Text remains readable
   - [ ] Buttons touchable

### Mobile View (<768px)
1. Resize browser to **375px width** (iPhone size)
2. Or use DevTools mobile emulation
3. Verify:
   - [ ] Hamburger menu appears
   - [ ] Sidebar hidden by default
   - [ ] Cards stack vertically
   - [ ] Touch-friendly buttons
   - [ ] Text doesn't overflow
   - [ ] Can scroll vertically

---

## ✅ Step 7: Test UI Elements

### Buttons
- [ ] Login button has gradient background
- [ ] Hover effect works (slight raise/shadow)
- [ ] Focus state visible (outline)

### Form Inputs
- [ ] Typing in email field works
- [ ] Typing in password field shows dots
- [ ] Focus state shows blue border
- [ ] Placeholder text visible when empty

### Cards
- [ ] Stat cards have shadows
- [ ] Hover effect lifts card slightly
- [ ] Activity items have left border color
- [ ] Status dots have glow effect (online indicators)

### Colors
- [ ] Purple gradient visible (login page)
- [ ] Green used for "success" items
- [ ] Red used for "error/revoked" items
- [ ] Orange used for "warning/pending"
- [ ] Blue used for "info" items

### Animations
- [ ] Page transitions smooth (no flashing)
- [ ] Hover effects animate smoothly
- [ ] No jank or stuttering

---

## ✅ Step 8: Test Browser Features

### Console (F12 → Console tab)
- [ ] No red errors
- [ ] No warnings about missing resources
- [ ] No CORS errors (unless backend not running)

### Network (F12 → Network tab)
1. Do login flow
2. Verify API calls:
   - [ ] `POST /ui/auth/login` → 200 OK (or similar)
   - [ ] `POST /ui/auth/mfa/verify` → 200 OK
   - [ ] Response data visible in Network tab

### Application (F12 → Application tab)
After login, verify localStorage contains:
- [ ] `accessToken` - JWT token stored
- [ ] `refreshToken` - Refresh token stored
- [ ] `user` - User data object
- [ ] `tenant` - Selected organization
- [ ] `username` - User email

### After Logout:
- [ ] All tokens cleared from localStorage
- [ ] User object removed

---

## ✅ Step 9: Test Accessibility

### Keyboard Navigation
1. Press **Tab** key repeatedly
2. Verify:
   - [ ] Can tab through all buttons
   - [ ] Focus outline visible
   - [ ] Can press **Enter** on buttons
   - [ ] Tab order makes sense (left-to-right, top-to-bottom)

### Screen Reader (Optional)
- Use browser accessibility inspector
- Verify ARIA labels on buttons

### Color Contrast
- [ ] Text readable on backgrounds
- [ ] Status indicators distinct (not just color)

---

## ✅ Step 10: Test Performance

### Load Time
1. Refresh page (F5)
2. Check **Performance** tab in DevTools
3. Verify:
   - [ ] Page loads in < 2 seconds
   - [ ] No long tasks blocking UI

### Bundle Size
1. Open DevTools → **Application** → **Static**
2. Verify:
   - [ ] JavaScript bundle reasonable size
   - [ ] CSS bundled efficiently
   - [ ] Images optimized (if any)

---

## 🐛 Common Issues & Fixes

### Issue: Blank Page
**Solution:**
- Check browser console (F12)
- Verify backend running on port 8080
- Try clearing cache: Ctrl+Shift+Delete

### Issue: Port 3000 Already In Use
**Solution:**
```bash
npm run dev -- --port 3001  # Use different port
```

### Issue: Backend Not Found
**Solution:**
- Start backend: `mvn spring-boot:run`
- Check it's running on port 8080
- Verify in `vite.config.js` proxy settings

### Issue: Login Fails
**Solution:**
- Check browser console for error
- Verify backend is responding
- Try correct credentials: admin@example.com / password123

### Issue: Responsive Design Broken
**Solution:**
- Hard refresh: Ctrl+F5 (Windows) or Cmd+Shift+R (Mac)
- Check CSS files loaded
- Verify no CSS errors in console

---

## ✅ Final Verification Checklist

Before moving to Stage 2, verify ALL of these:

- [ ] Frontend loads without errors
- [ ] Login form displays correctly
- [ ] Can login with demo credentials
- [ ] MFA form appears after login
- [ ] Can verify MFA and reach dashboard
- [ ] Dashboard shows all sections
- [ ] Statistics cards display data
- [ ] System status shows all items
- [ ] Quick actions visible
- [ ] Activity feed shows items
- [ ] Navigation menu works
- [ ] Logout clears session
- [ ] Responsive design works (desktop/tablet/mobile)
- [ ] No console errors
- [ ] API calls visible in Network tab
- [ ] localStorage tokens stored properly
- [ ] All styling looks professional
- [ ] Animations smooth
- [ ] Button hover/focus states work

---

## 🎯 Success Criteria

✅ **Stage 1 is VERIFIED COMPLETE when:**

1. Frontend runs without errors
2. Can login with demo credentials
3. Dashboard displays all data
4. Navigation works properly
5. Responsive design tested
6. No console errors/warnings
7. API integration working
8. UI looks professional

---

## 📞 If Tests Fail

1. **Check console errors** (F12 → Console)
2. **Verify backend running** (port 8080)
3. **Check network requests** (F12 → Network)
4. **Read documentation** (FRONTEND_STAGE1.md)
5. **Clear cache** (Ctrl+Shift+Delete)

---

**Good luck! 🚀 Once verified, ready for Stage 2!**

