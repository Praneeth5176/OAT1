import React from 'react'
import { Link, useLocation } from 'react-router-dom'
import './Sidebar.css'

export const Sidebar = ({ isOpen }) => {
  const location = useLocation()

  const menuItems = [
    {
      label: 'Dashboard',
      icon: '📊',
      path: '/dashboard',
      badge: 'Stage 1'
    },
    {
      label: 'Admin Management',
      icon: '👥',
      path: '/admin',
      badge: 'Stage 2',
      disabled: true
    },
    {
      label: 'CA Management',
      icon: '🏛️',
      path: '/ca',
      badge: 'Stage 3',
      disabled: true
    },
    {
      label: 'Certificate Enrollment',
      icon: '📜',
      path: '/enrollment',
      badge: 'Stage 4',
      disabled: true
    },
    {
      label: 'KMS Configuration',
      icon: '🔐',
      path: '/kms',
      badge: 'Stage 5',
      disabled: true
    },
    {
      label: 'Approvals',
      icon: '✅',
      path: '/approvals',
      badge: 'Stage 6',
      disabled: true
    },
    {
      label: 'Reports',
      icon: '📈',
      path: '/reports',
      badge: 'Stage 7',
      disabled: true
    },
  ]

  return (
    <aside className={`sidebar ${isOpen ? 'open' : 'closed'}`}>
      <nav className="sidebar-nav">
        {menuItems.map((item) => (
          <div key={item.path} className="menu-item-wrapper">
            {item.disabled ? (
              <span
                className="menu-item disabled"
                title="Coming soon"
              >
                <span className="menu-icon">{item.icon}</span>
                <span className="menu-label">{item.label}</span>
                <span className="menu-badge">{item.badge}</span>
              </span>
            ) : (
              <Link
                to={item.path}
                className={`menu-item ${location.pathname === item.path ? 'active' : ''}`}
              >
                <span className="menu-icon">{item.icon}</span>
                <span className="menu-label">{item.label}</span>
                {item.badge && <span className="menu-badge">{item.badge}</span>}
              </Link>
            )}
          </div>
        ))}
      </nav>

      <div className="sidebar-footer">
        <p className="version">v1.0.0</p>
        <p className="status">Isuzu OTA PKI</p>
      </div>
    </aside>
  )
}

