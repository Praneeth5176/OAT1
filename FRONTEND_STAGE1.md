# PKI & KMS Portal - React Frontend

**Stage 1: Auth & Portal Shell (Foundation)**

This is the React-based admin portal for managing the Automotive OTA PKI and Key Management Server (KMS) solution as specified in the Isuzu Requirement Specification Document (V3.2).

## 📋 Stage 1 Components

### ✅ Completed in Stage 1:
1. **Authentication System**
   - Login page with email/password + organization selection
   - Multi-Factor Authentication (MFA) with TOTP and FIDO2 support
   - Session management with JWT tokens
   - Automatic token refresh

2. **Portal Shell**
   - Responsive top navigation bar with user menu
   - Collapsible sidebar navigation
   - Protected routes for authenticated users
   - Landing dashboard

3. **Dashboard Page**
   - Real-time statistics cards (Total, Active, Revoked, Pending)
   - System health status monitor
   - Quick action buttons (disabled for future stages)
   - Recent activity feed
   - Documentation links

4. **Navigation & Layout**
   - 7-stage menu with badges showing feature roadmap
   - Responsive design for desktop, tablet, mobile
   - Professional UI with gradient effects

## 🚀 Getting Started

### Prerequisites
- Node.js 20.x or higher
- npm or yarn package manager

### Installation

```bash
cd /home/ganji.praneeth/Downloads/demo

# Install dependencies
npm install
```

### Development Server

```bash
# Start the development server on http://localhost:3000
npm run dev
```

The app will automatically proxy API requests to `http://localhost:8080/ui/...`

### Build for Production

```bash
# Build the app for production
npm run build

# Preview the production build
npm run preview
```

## 📁 Project Structure

```
src/
├── main.jsx                    # React entry point
├── App.jsx                     # Main app router
├── App.css                     # Global styles
│
├── contexts/
│   └── AuthContext.jsx         # Auth state management
│
├── components/
│   ├── ProtectedRoute.jsx      # Route protection HOC
│   ├── LoadingSpinner.jsx      # Loading indicator
│   └── LoadingSpinner.css
│
├── layouts/
│   ├── PortalLayout.jsx        # Main layout wrapper
│   ├── PortalLayout.css
│   ├── Topbar.jsx              # Top navigation
│   ├── Topbar.css
│   ├── Sidebar.jsx             # Left sidebar menu
│   └── Sidebar.css
│
└── pages/
    ├── LoginPage.jsx           # Login & MFA page
    ├── LoginPage.css
    ├── DashboardPage.jsx       # Main dashboard
    └── DashboardPage.css

vite.config.js                  # Vite configuration
index.html                       # HTML entry point
package.json                     # Dependencies & scripts
```

## 🔐 Authentication Flow

### Login Process:
1. User enters email, password, and selects organization
2. Frontend sends POST request to `/ui/auth/login`
3. Backend returns `ChallengeId` and list of MFA methods
4. User is prompted for MFA code (TOTP or FIDO2)
5. Frontend sends POST request to `/ui/auth/mfa/verify`
6. Backend returns `accessToken`, `refreshToken`, and `roles`
7. Tokens stored in localStorage; user redirected to dashboard

### Session Management:
- Access tokens stored in localStorage
- Refresh tokens handled automatically by Axios interceptors
- Protected routes check authentication status
- Logout clears all tokens and session data

## 🎯 Backend API Endpoints Used in Stage 1

### Authentication
```
POST /ui/auth/login
Request: { username, password, tenant }
Response: { ChallengeId, mfaMethods[], expiresInSeconds }

POST /ui/auth/mfa/verify
Request: { challengeId, method, code }
Response: { accessToken, refreshToken, expiresIn, roles[] }
```

## 🎨 Design System

### Colors
- **Primary**: `#667eea` → `#764ba2` (gradient)
- **Success**: `#48bb78` (green)
- **Warning**: `#ed8936` (orange)
- **Error**: `#f56565` (red)
- **Info**: `#4299e1` (blue)

### Typography
- **Font Family**: System fonts (-apple-system, Segoe UI, etc.)
- **Headings**: 700 weight
- **Body**: 400 weight
- **Small**: 12px font size

### Spacing
- Gap unit: 8px (8, 16, 24, 32, 48px)
- Padding: 12px, 16px, 20px, 24px
- Border radius: 6px, 8px, 12px

## 📦 Dependencies

### Production
- **react** (19.2.4) - UI library
- **react-dom** (19.2.4) - React DOM rendering
- **react-router-dom** (7.13.2) - Client-side routing
- **axios** (1.14.0) - HTTP client

### Development
- **vite** (8.0.3) - Build tool
- **@vitejs/plugin-react** (6.0.1) - React plugin for Vite

## 🔄 Proxy Configuration

Development server proxies API requests:
```
http://localhost:3000/ui/* → http://localhost:8080/ui/*
```

Configure in `vite.config.js` if backend runs on different port.

## 📱 Responsive Breakpoints

- Desktop: > 1024px
- Tablet: 768px - 1024px
- Mobile: < 768px

## 🧪 Testing Credentials (Demo)

```
Email: admin@example.com
Password: password123
Organization: OEM-A (HISOL)
MFA Code: 123456 (mock)
```

## 🛣️ Roadmap - Next Stages

- **Stage 2**: Admin Management (Users, Roles, Tenants)
- **Stage 3**: CA Management (Certificate Authorities)
- **Stage 4**: Certificate Enrollment & CLM
- **Stage 5**: KMS Configuration & Policy
- **Stage 6**: Approvals & Dual-Control Inbox
- **Stage 7**: Reporting & Operational Dashboards

## 🐛 Known Limitations (Stage 1)

1. MFA verification is mock-only (returns success for any code)
2. No persistent data storage (mock data only)
3. No real backend integration yet
4. Some menu items are disabled (marked as "Coming soon")
5. Activity log shows mock data

## 📝 Development Notes

### Adding New Pages
1. Create new file in `src/pages/`
2. Create corresponding CSS file
3. Add route to `src/App.jsx`
4. Add menu item to `src/layouts/Sidebar.jsx`

### Using the Auth Context
```javascript
import { useAuth } from '../contexts/AuthContext'

function MyComponent() {
  const { user, logout, isAuthenticated } = useAuth()
  // Use auth state
}
```

### API Calls with Axios
```javascript
import axios from 'axios'

const token = localStorage.getItem('accessToken')
const response = await axios.get('/ui/endpoint', {
  headers: {
    'Authorization': `Bearer ${token}`
  }
})
```

## 🚨 Troubleshooting

### Port 3000 already in use
```bash
# Kill the process or use a different port
npm run dev -- --port 3001
```

### CORS errors
Ensure backend has CORS enabled or configure proxy in `vite.config.js`

### Blank page after login
Check browser console for errors and ensure backend is running on port 8080

## 📞 Support

For issues or questions about the specification, refer to:
- Isuzu Requirement Specification Document (V3.2)
- Backend API documentation (coming with Stage 2+)

---

**Created**: April 2, 2026  
**Status**: Stage 1 Complete ✅  
**Version**: 1.0.0

