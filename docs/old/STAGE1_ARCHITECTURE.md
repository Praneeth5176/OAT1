# Stage 1 Architecture & Data Flow

## 🏗️ Component Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                          App.jsx                             │
│            (Routes: Login, Dashboard, Protected)             │
└──────────────────────────┬──────────────────────────────────┘
                           │
        ┌──────────────────┼──────────────────┐
        │                  │                  │
        ▼                  ▼                  ▼
   ┌────────────┐  ┌──────────────┐  ┌──────────────────┐
   │ LoginPage  │  │ ProtectedRoute│  │ AuthProvider     │
   │ (Public)   │  │ (Auth Check)  │  │ (State + Context)│
   └────────────┘  └──────────────┘  └──────────────────┘
        │                  │
        │          ┌────────┴────────┐
        │          │                 │
        │          ▼                 ▼
        │      ┌─────────────┐  ┌──────────────────┐
        │      │ PortalLayout│  │ LoadingSpinner   │
        │      │  (Main UI)  │  │ (Loading State)  │
        │      └──────┬──────┘  └──────────────────┘
        │             │
        │    ┌────────┴────────┐
        │    │                 │
        │    ▼                 ▼
        │ ┌────────┐      ┌─────────┐
        │ │ Topbar │      │ Sidebar │
        │ │        │      │         │
        │ │ User   │      │ Menu    │
        │ │ Menu   │      │ Items   │
        │ │        │      │         │
        │ └────────┘      └─────────┘
        │    │
        │    ▼
        │  ┌──────────────────┐
        │  │ DashboardPage    │
        │  │ (Main Content)   │
        │  └──────────────────┘
        │
        └─→ (Full portal layout)
```

## 🔐 Authentication Flow

```
┌──────────────┐
│  User Login  │
└──────┬───────┘
       │
       ▼
┌─────────────────────────────────────────┐
│ LoginPage                               │
│ - Email input                           │
│ - Password input                        │
│ - Organization selector                 │
└────────────────┬────────────────────────┘
                 │
                 ▼
        ┌────────────────┐
        │ POST /auth/login
        │ Request: {
        │   username,
        │   password,
        │   tenant
        │ }
        └────────┬───────┘
                 │
                 ▼
        ┌────────────────────────────┐
        │ Backend Response           │
        │ {                          │
        │   ChallengeId,             │
        │   mfaMethods: [totp,...]   │
        │ }                          │
        └────────┬───────────────────┘
                 │
                 ▼
        ┌─────────────────────────────┐
        │ MFA Verification Page       │
        │ - Method selector           │
        │ - 6-digit code input        │
        └────────┬────────────────────┘
                 │
                 ▼
        ┌────────────────┐
        │ POST /auth/mfa/verify
        │ Request: {
        │   challengeId,
        │   method: 'totp',
        │   code: '123456'
        │ }
        └────────┬───────┘
                 │
                 ▼
        ┌──────────────────────────────┐
        │ Backend Response             │
        │ {                            │
        │   accessToken: <JWT>,        │
        │   refreshToken: <JWT>,       │
        │   roles: ['PKI_ADMIN']       │
        │ }                            │
        └────────┬─────────────────────┘
                 │
                 ▼
        ┌──────────────────────────────┐
        │ AuthContext Updates          │
        │ - setUser(userData)          │
        │ - Store tokens in localStorage│
        │ - Set isAuthenticated=true   │
        └────────┬─────────────────────┘
                 │
                 ▼
        ┌──────────────────────────────┐
        │ Redirect to /dashboard       │
        │ (Protected Route Allows)     │
        └──────────────────────────────┘
```

## 📊 State Management

```
┌─────────────────────────────────────────────────────┐
│                  AuthContext                        │
│                                                     │
│  State:                                             │
│  ├─ user {                                          │
│  │   roles: ['PKI_ADMIN'],                          │
│  │   tenant: 'OEM-A',                               │
│  │   username: 'admin@example.com'                  │
│  │ }                                                │
│  ├─ loading: boolean                                │
│  ├─ mfaRequired: boolean                            │
│  ├─ challengeId: string                             │
│  ├─ isAuthenticated: boolean                        │
│  │                                                 │
│  Functions:                                         │
│  ├─ login(username, password, tenant)              │
│  ├─ verifyMfa(challengeId, method, code)           │
│  ├─ logout()                                        │
│  │                                                 │
│  Storage:                                           │
│  ├─ localStorage.accessToken                        │
│  ├─ localStorage.refreshToken                       │
│  ├─ localStorage.user                               │
│  ├─ localStorage.tenant                             │
│  └─ localStorage.username                           │
└─────────────────────────────────────────────────────┘
```

## 🗂️ Component Hierarchy

```
App (Router)
│
├── Route: /login
│   └── LoginPage
│       ├── Login Form (Step 1)
│       └── MFA Form (Step 2)
│
├── Route: /dashboard (Protected)
│   └── PortalLayout
│       ├── Topbar
│       │   ├── Menu Toggle
│       │   ├── Logo
│       │   ├── User Info
│       │   └── User Dropdown
│       │
│       ├── Sidebar
│       │   ├── Dashboard (✅ Enabled)
│       │   ├── Admin Management (🔒 Stage 2)
│       │   ├── CA Management (🔒 Stage 3)
│       │   ├── Certificate Enrollment (🔒 Stage 4)
│       │   ├── KMS Configuration (🔒 Stage 5)
│       │   ├── Approvals (🔒 Stage 6)
│       │   └── Reports (🔒 Stage 7)
│       │
│       └── Main Content
│           └── DashboardPage
│               ├── Statistics Section
│               │   ├── StatCard (Total)
│               │   ├── StatCard (Active)
│               │   ├── StatCard (Revoked)
│               │   └── StatCard (Pending)
│               │
│               ├── System Status Section
│               │
│               ├── Quick Actions Section
│               │
│               ├── Activity Feed Section
│               │   └── ActivityLog
│               │
│               └── Documentation Section
```

## 🔄 API Request Flow

```
React Component
      ↓
useAuth() Hook
      ↓
login() / verifyMfa() / logout()
      ↓
axios.post('/ui/auth/login')
      ↓
Vite Dev Server Proxy
      ↓
http://localhost:8080/ui/auth/login
      ↓
Spring Boot Backend
      ↓
AuthController
      ↓
Response JSON
      ↓
axios resolves promise
      ↓
AuthContext updates state
      ↓
React re-renders
      ↓
User logged in ✅
```

## 📱 Responsive Layout

```
Desktop (>1024px)
┌─────────────────────────────────┐
│        Topbar (64px)            │
├─────────┬──────────────────────┤
│         │                      │
│ Sidebar │   Main Content       │
│ (280px) │   (Flexible)         │
│         │                      │
│         │                      │
└─────────┴──────────────────────┘

Tablet (768px - 1024px)
┌─────────────────────────────────┐
│    Topbar + Menu Toggle         │
├─────────────────────────────────┤
│                                 │
│    Main Content                 │
│    (Sidebar hidden)             │
│                                 │
└─────────────────────────────────┘

Mobile (<768px)
┌──────────────────────┐
│ Menu | Logo | Avatar │
├──────────────────────┤
│                      │
│  Main Content        │
│                      │
│  [Sidebar Overlay]   │
│  ├─ Dashboard        │
│  ├─ Admin (Soon)     │
│  └─ ...              │
└──────────────────────┘
```

## 🎯 User Interaction Flow

```
1. Visit http://localhost:3000
   ↓
2. Redirect to /login (no token)
   ↓
3. User enters credentials
   ↓
4. Click "Login" button
   ↓
5. MFA page appears
   ↓
6. Enter 6-digit code
   ↓
7. Click "Verify & Login"
   ↓
8. Tokens stored in localStorage
   ↓
9. Redirect to /dashboard
   ↓
10. Dashboard displays with user data
   ↓
11. User can navigate sidebar (disabled items show "Soon")
   ↓
12. Click user avatar → logout option
   ↓
13. Click logout → clear tokens, redirect to /login
```

## 📦 Build & Deployment Pipeline

```
npm install
    ↓
npm run dev (Development)
    ↓
Source files (JSX + CSS)
    ↓
Vite bundler
    ↓
Hot module replacement (HMR)
    ↓
Browser at http://localhost:3000
    
     OR
    
npm run build (Production)
    ↓
Minified + optimized bundle
    ↓
Output: src/main/resources/static/dist/
    ↓
Deploy with Spring Boot
    ↓
Production at /
```

---

**This architecture ensures**:
- ✅ Clean separation of concerns
- ✅ Scalable component structure
- ✅ Centralized auth state
- ✅ Protected routes
- ✅ Responsive design
- ✅ Easy integration with backend

