import React from 'react'
import { useAuth } from '../contexts/AuthContext'
import { useNavigate } from 'react-router-dom'
import { LanguageSwitcher } from '../components/LanguageSwitcher'
import './Topbar.css'

export const Topbar = ({ onMenuToggle, sidebarOpen }) => {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  return (
    <header className="topbar">
      <div className="topbar-left">
        <button
          className="menu-toggle"
          onClick={onMenuToggle}
          title="Toggle sidebar"
        >
          <svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
            <line x1="3" y1="12" x2="21" y2="12"></line>
            <line x1="3" y1="6" x2="21" y2="6"></line>
            <line x1="3" y1="18" x2="21" y2="18"></line>
          </svg>
        </button>
        <div className="topbar-logo">
          <h2>PKI & KMS</h2>
        </div>
      </div>

      <div className="topbar-right">
        <LanguageSwitcher />
        <div className="user-info">
          <span className="user-name">{user?.username}</span>
          <span className="user-role">{user?.roles?.[0] || 'User'}</span>
        </div>
        <div className="user-menu">
          <button className="user-avatar" title="User menu">
            {user?.username?.charAt(0).toUpperCase()}
          </button>
          <div className="dropdown-menu">
            <a href="#profile">Profile</a>
            <a href="#settings">Settings</a>
            <hr />
            <button onClick={handleLogout} className="logout-btn">
              Logout
            </button>
          </div>
        </div>
      </div>
    </header>
  )
}
