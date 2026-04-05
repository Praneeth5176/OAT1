# Stage 1 UI Mockups & Screens

## 📱 Screen Layouts

### 1. LOGIN PAGE

```
┌─────────────────────────────────────────────────────────┐
│                                                         │
│           ╔═══════════════════════════════╗            │
│           ║   PKI & KMS Portal            ║            │
│           ║                               ║            │
│           ║  Automotive OTA Security      ║            │
│           ║         Management            ║            │
│           ╚═══════════════════════════════╝            │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │ Organization *              │              │
│           │ ┌─────────────────────────┐ │              │
│           │ │ OEM-A (HISOL)           │ │              │
│           │ └─────────────────────────┘ │              │
│           └─────────────────────────────┘              │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │ Email / Username *          │              │
│           │ ┌─────────────────────────┐ │              │
│           │ │ admin@example.com       │ │              │
│           │ └─────────────────────────┘ │              │
│           └─────────────────────────────┘              │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │ Password *                  │              │
│           │ ┌─────────────────────────┐ │              │
│           │ │ ••••••••                │ │              │
│           │ └─────────────────────────┘ │              │
│           └─────────────────────────────┘              │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │      [ Login ]              │              │
│           └─────────────────────────────┘              │
│                                                         │
│           Demo: admin@example.com / password123        │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

### 2. MFA PAGE

```
┌─────────────────────────────────────────────────────────┐
│                                                         │
│           ╔═══════════════════════════════╗            │
│           ║ Multi-Factor Authentication  ║            │
│           ║                               ║            │
│           ║ Enter code from authenticator║            │
│           ╚═══════════════════════════════╝            │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │ Authentication Method *     │              │
│           │ ┌─────────────────────────┐ │              │
│           │ │ TOTP (Google Auth...)   │ │              │
│           │ └─────────────────────────┘ │              │
│           └─────────────────────────────┘              │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │ Authentication Code *       │              │
│           │ ┌─────────────────────────┐ │              │
│           │ │ 000000                  │ │              │
│           │ └─────────────────────────┘ │              │
│           │ Enter 6-digit code          │              │
│           └─────────────────────────────┘              │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │   [ Verify & Login ]        │              │
│           └─────────────────────────────┘              │
│                                                         │
│           ┌─────────────────────────────┐              │
│           │   [ Back to Login ]         │              │
│           └─────────────────────────────┘              │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

### 3. PORTAL SHELL (Logged In)

```
┌──────────────────────────────────────────────────────────────────┐
│ ☰ PKI & KMS                     admin@example.com  PKI_ADMIN  👤 │
├──────┬────────────────────────────────────────────────────────────┤
│      │                                                            │
│  📊  │                     DASHBOARD                             │
│ Dash │  Welcome to PKI & KMS Management Portal                   │
│      │                                                            │
│ 👥   │  ┌──────────────┐ ┌──────────────┐ ┌──────────────┐      │
│ Admin│  │📜   1250     │ │✓   1200      │ │✗    50       │      │
│      │  │Total         │ │Active        │ │Revoked       │      │
│ 🏛️   │  └──────────────┘ └──────────────┘ └──────────────┘      │
│ CA   │                                                            │
│      │  ┌──────────────────────────────────────────────────────┐ │
│      │  │ System Status                            ✓ Healthy  │ │
│ 📜   │  │ Region 1 (AP-South)      ● Online                   │ │
│ Cert │  │ Region 2 (EU-West)       ● Online                   │ │
│      │  │ HSM Connectivity         ● Online                   │ │
│ 🔐   │  │ OCSP Service             ● Online                   │ │
│ KMS  │  └──────────────────────────────────────────────────────┘ │
│      │                                                            │
│ ✅   │  ┌────────────┐ ┌────────────┐ ┌────────────┐            │
│App   │  │📜 Issue    │ │🔄 Renew    │ │✗ Revoke    │            │
│      │  │Certificate │ │Certificate │ │Certificate │            │
│ 📈   │  └────────────┘ └────────────┘ └────────────┘            │
│ Rept │  ┌────────────┐ ┌────────────┐ ┌────────────┐            │
│      │  │👥 Manage   │ │🏛️ CA       │ │📊 View     │            │
│      │  │Users [Soon]│ │Management  │ │Reports     │            │
│      │  │            │ │[Soon]      │ │[Soon]      │            │
│      │  └────────────┘ └────────────┘ └────────────┘            │
│      │                                                            │
└──────┴────────────────────────────────────────────────────────────┘
```

### 4. DASHBOARD FULL VIEW

```
┌──────────────────────────────────────────────────────────────────┐
│ Dashboard                                                        │
│ Welcome to PKI & KMS Management Portal                          │
│                                                                  │
│ Statistics                                                       │
│ ┌──────────────────┐ ┌──────────────────┐ ┌──────────────────┐ │
│ │ 📜 Total         │ │ ✓ Active         │ │ ✗ Revoked        │ │
│ │ Certificates     │ │ Certificates     │ │ Certificates     │ │
│ │ 1,250            │ │ 1,200            │ │ 50               │ │
│ └──────────────────┘ └──────────────────┘ └──────────────────┘ │
│                                                                  │
│ ┌──────────────────┐                                            │
│ │ ⏳ Pending        │                                            │
│ │ Approvals        │                                            │
│ │ 3                │                                            │
│ └──────────────────┘                                            │
│                                                                  │
│ System Status                │ Quick Actions                    │
│ ┌────────────────────┐      │ ┌────────────────────────────┐   │
│ │ Region 1  ● Online │      │ │ 📜 Issue    🔄 Renew   ✗ R  │   │
│ │ Region 2  ● Online │      │ │ 👥 Manage   🏛️ CA      📊 R  │   │
│ │ HSM       ● Online │      │ │                            │   │
│ │ OCSP      ● Online │      │ │                            │   │
│ └────────────────────┘      │ └────────────────────────────┘   │
│                                                                  │
│ Recent Activity              │ Documentation                    │
│ ┌────────────────────┐      │ ┌────────────────────────────┐   │
│ │ ✓ Certificate      │      │ │ 📄 Getting Started Guide   │   │
│ │   issued           │      │ │ 🔗 API Documentation       │   │
│ │ DEVICE-001 by      │      │ │ ❓ FAQ                      │   │
│ │ admin@ex.com       │      │ │                            │   │
│ │ 2 hours ago        │      │ │                            │   │
│ │                    │      │ │                            │   │
│ │ 🔄 Certificate     │      │ │                            │   │
│ │    renewed         │      │ │                            │   │
│ │ SERVER-042         │      │ │                            │   │
│ │ by ops@ex.com      │      │ │                            │   │
│ │ 4 hours ago        │      │ │                            │   │
│ │                    │      │ │                            │   │
│ │ ✗ Certificate      │      │ │                            │   │
│ │    revoked         │      │ │                            │   │
│ │ DEVICE-005         │      │ │                            │   │
│ │ by security@ex.com │      │ │                            │   │
│ │ 1 day ago          │      │ │                            │   │
│ └────────────────────┘      │ └────────────────────────────┘   │
│                                                                  │
└──────────────────────────────────────────────────────────────────┘
```

### 5. SIDEBAR MENU EXPANDED

```
┌─────────────────┐
│ 📊 Dashboard    │ ← Enabled (Stage 1)
│ [Stage 1]       │
│                 │
│ 👥 Admin        │
│ Management      │ ← Disabled (Coming Soon)
│ [Stage 2]       │
│                 │
│ 🏛️ CA           │
│ Management      │ ← Disabled (Coming Soon)
│ [Stage 3]       │
│                 │
│ 📜 Certificate  │
│ Enrollment      │ ← Disabled (Coming Soon)
│ [Stage 4]       │
│                 │
│ 🔐 KMS Config   │
│ [Stage 5]       │ ← Disabled (Coming Soon)
│                 │
│ ✅ Approvals    │
│ [Stage 6]       │ ← Disabled (Coming Soon)
│                 │
│ 📈 Reports      │
│ [Stage 7]       │ ← Disabled (Coming Soon)
│                 │
│ ───────────────│
│ v1.0.0          │
│ Isuzu OTA PKI   │
└─────────────────┘
```

### 6. USER DROPDOWN MENU

```
┌───────────────────────────┐
│ Profile                   │
│ Settings                  │
│ ─────────────────────────│
│ Logout                    │
└───────────────────────────┘
```

## 🎨 Design System Details

### Colors Used
```
Primary Gradient:   #667eea → #764ba2 (Purple)
Success:            #48bb78 (Green)
Warning:            #ed8936 (Orange)
Error:              #f56565 (Red)
Info:               #4299e1 (Blue)

Backgrounds:
  White:            #ffffff
  Light:            #fafafa
  Neutral:          #f5f5f5

Text:
  Dark:             #333333
  Medium:           #666666
  Light:            #999999
  Lighter:          #cccccc

Borders:
  Light:            #e0e0e0
  Lighter:          #f0f0f0
```

### Spacing
```
Small:              8px
Medium:             16px
Large:              24px
Extra Large:        32px
Huge:               48px
```

### Border Radius
```
Small:              6px
Medium:             8px
Large:              12px
Full:               50% (circles)
```

### Shadows
```
Small:    0 2px 8px rgba(0, 0, 0, 0.08)
Medium:   0 4px 16px rgba(0, 0, 0, 0.12)
Large:    0 20px 60px rgba(0, 0, 0, 0.3)
```

### Typography
```
H1:  32px, weight 700
H2:  20px, weight 700
H3:  16px, weight 700
Body: 14px, weight 400, 500
Small: 12px, weight 400
Label: 14px, weight 600
```

## 📐 Responsive Breakpoints

### Desktop (>1024px)
```
┌────────────────────────────────────────────────┐
│         Full width layout                      │
│ Sidebar + Main content side by side            │
│ All features visible                           │
└────────────────────────────────────────────────┘
```

### Tablet (768px - 1024px)
```
┌──────────────────────────────────┐
│  Menu toggle + main content      │
│  Sidebar hidden (can toggle)     │
│  Stats in 2 columns              │
└──────────────────────────────────┘
```

### Mobile (<768px)
```
┌─────────────────┐
│ Menu + Content  │
│ Sidebar overlay │
│ Stats stacked   │
└─────────────────┘
```

## 🎯 Interactive Elements

### Buttons
```
Default:  bg-white, border-gray
Hover:    bg-light-gray
Active:   bg-gradient (primary)
Disabled: opacity 0.6, cursor not-allowed
```

### Form Inputs
```
Default:  border-gray, white bg
Focus:    border-primary, shadow
Error:    border-red, error message
Valid:    border-green, checkmark
```

### Cards
```
Default:    white bg, subtle shadow
Hover:      slightly elevated, stronger shadow
Active:     primary border-left
Disabled:   opacity 0.5, grayscale
```

### Status Indicators
```
✓ Online:   green circle with glow
● Offline:  gray circle
⚠ Warning:  orange icon
✗ Error:    red icon
⏳ Pending:  orange icon
```

---

**All screens are fully responsive and mobile-friendly!**

