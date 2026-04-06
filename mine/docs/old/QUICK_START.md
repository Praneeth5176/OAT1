# 🚀 React Frontend - Quick Setup Guide

## Installation & Running

### 1️⃣ Install Dependencies
```bash
cd /home/ganji.praneeth/Downloads/demo
npm install
```

### 2️⃣ Start Development Server
```bash
npm run dev
```
Opens: **http://localhost:3000**

### 3️⃣ Login Credentials
```
Email: admin@example.com
Password: password123
Organization: OEM-A
MFA Code: 123456
```

---

## 📋 Stage 1 Features

✅ **Login Page**
- Email/password authentication
- Organization selection
- MFA (TOTP & FIDO2 ready)

✅ **Portal Shell**
- Top navigation bar
- Collapsible sidebar
- 7-stage roadmap navigation
- User menu with logout

✅ **Dashboard**
- Statistics cards
- System health status
- Quick action buttons
- Activity feed
- Documentation links

✅ **Navigation**
- Protected routes
- Session management
- Automatic redirects

---

## 📁 Project Files Created

### React Component Structure
```
src/
├── main.jsx                    # Entry point
├── App.jsx                     # Router setup
├── contexts/AuthContext.jsx    # Auth state
├── components/                 # Reusable components
│   ├── ProtectedRoute.jsx
│   └── LoadingSpinner.jsx
├── layouts/                    # Layout components
│   ├── PortalLayout.jsx
│   ├── Topbar.jsx
│   └── Sidebar.jsx
└── pages/                      # Page components
    ├── LoginPage.jsx
    └── DashboardPage.jsx
```

### Configuration Files
- `vite.config.js` - Build & dev server
- `index.html` - Entry HTML
- `package.json` - Dependencies

### Styling
- Global CSS + component-specific CSS
- Gradient design system
- Responsive layouts

---

## 🔄 API Integration

Backend endpoints used:
```
POST /ui/auth/login
POST /ui/auth/mfa/verify
```

Proxy configured in `vite.config.js`:
- Dev requests to `http://localhost:3000/*` 
- Forward to `http://localhost:8080/*`

---

## 🎨 UI Features

✨ **Professional Design**
- Gradient backgrounds (#667eea → #764ba2)
- Smooth animations
- Responsive grid layouts
- Hover effects
- Loading spinners
- Status badges

🎯 **User Experience**
- Quick action buttons
- System health monitoring
- Activity timeline
- Sidebar collapsing
- User dropdown menu

---

## ⚡ Next Steps

### To Build Stage 2 (Admin Management):
1. Create `src/pages/AdminPage.jsx`
2. Add admin routes to `App.jsx`
3. Implement user CRUD forms
4. Add role management UI
5. Create audit log viewer

### To Continue Development:
1. Integrate real backend APIs
2. Add form validation
3. Implement error handling
4. Add loading states
5. Create data tables with sorting/filtering

---

## 🛠️ Build for Production

```bash
npm run build
```

Outputs to: `src/main/resources/static/dist/`

---

## 📞 Commands Reference

| Command | Purpose |
|---------|---------|
| `npm run dev` | Start dev server (port 3000) |
| `npm run build` | Build for production |
| `npm run preview` | Preview production build |
| `npm install` | Install dependencies |

---

**Status**: ✅ Stage 1 Complete  
**Ready for**: Stage 2 - Admin Management

