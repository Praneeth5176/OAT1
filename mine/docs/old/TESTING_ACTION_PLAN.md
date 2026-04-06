# 🎯 STAGE 1 - TESTING ACTION PLAN

## 📋 What You Need to Do (In Order)

---

## ✅ STEP 1: Prepare Environment (5 minutes)

### 1.1 Check Node.js Installation
```bash
node --version     # Should show v20.x or higher
npm --version      # Should show v10.x or higher
```

If not installed:
- Download from: https://nodejs.org/
- Install Node.js LTS version
- Restart terminal

### 1.2 Navigate to Project
```bash
cd /home/ganji.praneeth/Downloads/demo
```

### 1.3 Install Dependencies (First Time Only)
```bash
npm install
```
Takes: ~30-60 seconds

---

## ✅ STEP 2: Start Frontend (2 minutes)

### 2.1 Start Development Server
```bash
npm run dev
```

You should see output like:
```
VITE v8.0.3  ready in XXX ms

➜  Local:   http://localhost:3000/
➜  press h to show help
```

### 2.2 Open Browser
Go to: **http://localhost:3000**

You should see the **Login Page** with purple gradient background

---

## ✅ STEP 3: Test Login (1 minute)

### 3.1 Fill Login Form
1. **Organization**: Keep as "OEM-A"
2. **Email**: Type `admin@example.com`
3. **Password**: Type `password123`

### 3.2 Click Login Button
- Click the **Login** button
- Should NOT show errors
- Should transition to MFA page

---

## ✅ STEP 4: Test MFA (1 minute)

### 4.1 You Should See MFA Form
- Title: "Multi-Factor Authentication"
- Text: "Enter code from authenticator app"
- Method dropdown: "TOTP"
- Code input field

### 4.2 Enter Code
1. **Method**: Keep as TOTP
2. **Code**: Enter any 6 digits: `123456`

### 4.3 Click Verify
- Click **Verify & Login** button
- Should NOT show errors
- Should redirect to Dashboard

---

## ✅ STEP 5: Verify Dashboard (2 minutes)

### 5.1 Check Layout
You should see:
- [ ] Topbar with logo and user info
- [ ] Sidebar with menu on left
- [ ] Main content area with dashboard
- [ ] Page is fully responsive

### 5.2 Check Statistics Section
4 cards should display:
- [ ] **Total Certificates**: 1,250 (with 📜 icon, blue border)
- [ ] **Active Certificates**: 1,200 (with ✓ icon, green border)
- [ ] **Revoked Certificates**: 50 (with ✗ icon, red border)
- [ ] **Pending Approvals**: 3 (with ⏳ icon, orange border)

### 5.3 Check System Status
All showing "Online" with green dots:
- [ ] Region 1 (AP-South): ● Online
- [ ] Region 2 (EU-West): ● Online
- [ ] HSM Connectivity: ● Online
- [ ] OCSP Service: ● Online

### 5.4 Check Quick Actions
6 buttons visible:
- [ ] Issue Certificate (enabled - blue)
- [ ] Renew Certificate (enabled - blue)
- [ ] Revoke Certificate (disabled - gray "Soon")
- [ ] Manage Users (disabled - gray "Soon")
- [ ] CA Management (disabled - gray "Soon")
- [ ] View Reports (disabled - gray "Soon")

### 5.5 Check Activity Feed
Should show recent activities:
- [ ] Certificate issued
- [ ] Certificate renewed
- [ ] Certificate revoked
- [ ] Policy updated

### 5.6 Check Navigation Menu
Sidebar shows 7 items:
- [ ] 📊 Dashboard (highlighted - Stage 1 enabled)
- [ ] 👥 Admin Management (grayed out - Stage 2)
- [ ] 🏛️ CA Management (grayed out - Stage 3)
- [ ] 📜 Certificate Enrollment (grayed out - Stage 4)
- [ ] 🔐 KMS Configuration (grayed out - Stage 5)
- [ ] ✅ Approvals (grayed out - Stage 6)
- [ ] 📈 Reports (grayed out - Stage 7)

---

## ✅ STEP 6: Test Navigation (1 minute)

### 6.1 Test Topbar
1. Click user avatar (circle with "A")
2. See dropdown menu with:
   - [ ] Profile option
   - [ ] Settings option
   - [ ] Logout button
3. Click dropdown again to close

### 6.2 Test Logout
1. Click user avatar
2. Click **Logout** button
3. Should return to Login page
4. Form should be empty

### 6.3 Test Login Again
Repeat login flow to verify it still works

---

## ✅ STEP 7: Test Responsive Design (2 minutes)

### 7.1 Desktop View
- Open DevTools: Press F12
- Set to full screen
- Check:
  - [ ] Sidebar visible
  - [ ] All 4 stat cards in one row
  - [ ] No text overflow
  - [ ] Everything properly spaced

### 7.2 Tablet View
- In DevTools, click device toggle (📱 icon)
- Select "iPad" or set width to 800px
- Check:
  - [ ] Layout adjusts
  - [ ] Sidebar hidden (hamburger menu available)
  - [ ] Cards visible
  - [ ] Text readable

### 7.3 Mobile View
- In DevTools, select "iPhone 12" or set width to 375px
- Check:
  - [ ] Hamburger menu (☰) appears
  - [ ] Sidebar hidden
  - [ ] Cards stack vertically
  - [ ] Buttons are touch-friendly
  - [ ] No horizontal scroll needed

---

## ✅ STEP 8: Check Console (1 minute)

### 8.1 Open Developer Console
- Press F12 (or Right-click → Inspect)
- Go to **Console** tab

### 8.2 Check for Errors
- [ ] No red error messages
- [ ] No orange warnings (if possible)
- [ ] Login/MFA API calls successful

### 8.3 Check Network Tab
- Go to **Network** tab
- Do login flow again
- Look for:
  - [ ] `POST /ui/auth/login` → Status 200 (success)
  - [ ] `POST /ui/auth/mfa/verify` → Status 200 (success)
  - [ ] Response shows tokens

---

## ✅ STEP 9: Verify Styling (1 minute)

### 9.1 Check Colors
- [ ] Purple gradient visible (login page)
- [ ] Green used for success/online items
- [ ] Red used for revoked items
- [ ] Orange used for pending items
- [ ] Blue used for info items

### 9.2 Check Effects
- [ ] Hover over buttons → slight lift + shadow
- [ ] Hover over cards → shadow increases
- [ ] Status dots → green glow effect
- [ ] Focus on inputs → blue border

### 9.3 Check Animations
- [ ] Smooth page transitions
- [ ] No flickering or jank
- [ ] Button clicks respond immediately

---

## ✅ STEP 10: Final Verification

### Check All Criteria
- [ ] Frontend runs without errors
- [ ] Login works with demo credentials
- [ ] MFA verification works
- [ ] Dashboard displays all data
- [ ] Navigation menu complete
- [ ] Logout clears session
- [ ] Responsive design tested (desktop/tablet/mobile)
- [ ] Console shows no errors
- [ ] All UI elements styled correctly
- [ ] Animations smooth

---

## 🎯 Success Criteria Met When

✅ You can:
1. See login page at http://localhost:3000
2. Login with admin@example.com / password123
3. Enter MFA code (123456)
4. See full dashboard with all sections
5. Navigate and logout
6. No errors in console
7. Responsive on all screen sizes

---

## 🎊 Stage 1 Verification Complete!

If ALL checkmarks are done → **Stage 1 is working! ✅**

---

## 📚 Documentation Files to Read

After testing, read these docs:
1. **QUICK_START.md** - Overview
2. **FRONTEND_STAGE1.md** - Complete reference
3. **STAGE1_ARCHITECTURE.md** - How it works
4. **STAGE1_UI_MOCKUPS.md** - UI specifications

---

## 🚀 Next Steps After Verification

Once Stage 1 is verified:
1. ✅ Stage 1 testing complete
2. 📋 Ready to build Stage 2
3. 🔨 I can build Admin Management (4-6 hours)
4. 🎯 Then Stages 3-7 sequentially

---

## ⏱️ Time Estimate

| Task | Time |
|------|------|
| Setup | 5 min |
| Start frontend | 2 min |
| Test login | 1 min |
| Test MFA | 1 min |
| Verify dashboard | 2 min |
| Test navigation | 1 min |
| Test responsive | 2 min |
| Check console | 1 min |
| Check styling | 1 min |
| **TOTAL** | **~16 minutes** |

---

## 🎯 Action NOW

### Right Now, Do This:
```bash
cd /home/ganji.praneeth/Downloads/demo
npm install
npm run dev
```

Then:
1. Open http://localhost:3000 in browser
2. Follow steps 3-10 above
3. Verify all checkmarks
4. Report back what you see!

---

**Ready? Let's go! 🚀**

