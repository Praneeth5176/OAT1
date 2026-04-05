import React from 'react'
import { useAuth } from '../contexts/AuthContext'
import { Topbar } from './Topbar'
import { Sidebar } from './Sidebar'
import './PortalLayout.css'

export const PortalLayout = ({ children }) => {
  const { user } = useAuth()
  const [sidebarOpen, setSidebarOpen] = React.useState(true)

  return (
    <div className="portal-layout">
      <Topbar
        onMenuToggle={() => setSidebarOpen(!sidebarOpen)}
        sidebarOpen={sidebarOpen}
      />
      <div className="portal-container">
        <Sidebar isOpen={sidebarOpen} />
        <main className="portal-main">
          {children}
        </main>
      </div>
    </div>
  )
}

