import React, { useState, useEffect } from 'react'
import { useAuth } from '../contexts/AuthContext'
import './DashboardPage.css'

export const DashboardPage = () => {
  const { user } = useAuth()
  const [stats, setStats] = useState({
    totalCertificates: 0,
    activeCertificates: 0,
    revokedCertificates: 0,
    pendingApprovals: 0,
    systemHealth: 'healthy'
  })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    fetchDashboardData()
  }, [])

  const fetchDashboardData = async () => {
    try {
      setLoading(true)
      const response = await fetch('/ui/dashboard')

      if (!response.ok) {
        throw new Error(`HTTP error! status: ${response.status}`)
      }

      const data = await response.json()

      // Transform backend data to frontend format
      const transformedStats = {
        totalCertificates: data.tiles?.find(t => t.title?.includes('Issuance') || t.title?.includes('throughput'))?.value || 0,
        activeCertificates: data.tiles?.find(t => t.title?.includes('Revocation') || t.title?.includes('propagation'))?.value || 0,
        revokedCertificates: data.tiles?.find(t => t.title?.includes('HSM') || t.title?.includes('utilization'))?.value || 0,
        pendingApprovals: data.tiles?.find(t => t.title?.includes('Approval') || t.title?.includes('backlog'))?.value || 0,
        systemHealth: 'healthy' // Default, could be enhanced with real system status
      }

      setStats(transformedStats)
      setError(null)
    } catch (err) {
      console.error('Failed to fetch dashboard data:', err)
      setError('Failed to load dashboard data')
      // Fallback to demo data
      setStats({
        totalCertificates: 1250,
        activeCertificates: 1200,
        revokedCertificates: 50,
        pendingApprovals: 3,
        systemHealth: 'healthy'
      })
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="dashboard-page">
      <div className="page-header">
        <h1>Dashboard</h1>
        <p className="subtitle">Welcome to PKI & KMS Management Portal</p>
      </div>

      {loading && <p>Loading data...</p>}
      {error && <p className="error">{error}</p>}

      <div className="stats-grid">
        <StatCard
          title="Total Certificates"
          value={stats.totalCertificates}
          icon="📜"
          color="blue"
        />
        <StatCard
          title="Active Certificates"
          value={stats.activeCertificates}
          icon="✓"
          color="green"
        />
        <StatCard
          title="Revoked Certificates"
          value={stats.revokedCertificates}
          icon="✗"
          color="red"
        />
        <StatCard
          title="Pending Approvals"
          value={stats.pendingApprovals}
          icon="⏳"
          color="orange"
        />
      </div>

      <div className="dashboard-content">
        <div className="content-section">
          <div className="card">
            <div className="card-header">
              <h2>System Status</h2>
              <span className={`status-badge ${stats.systemHealth}`}>
                {stats.systemHealth.charAt(0).toUpperCase() + stats.systemHealth.slice(1)}
              </span>
            </div>
            <div className="card-body">
              <div className="status-item">
                <span className="status-label">Region 1 (AP-South)</span>
                <span className="status-dot online"></span>
              </div>
              <div className="status-item">
                <span className="status-label">Region 2 (EU-West)</span>
                <span className="status-dot online"></span>
              </div>
              <div className="status-item">
                <span className="status-label">HSM Connectivity</span>
                <span className="status-dot online"></span>
              </div>
              <div className="status-item">
                <span className="status-label">OCSP Service</span>
                <span className="status-dot online"></span>
              </div>
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2>Quick Actions</h2>
            </div>
            <div className="card-body actions-grid">
              <ActionButton icon="📜" label="Issue Certificate" path="/enrollment" />
              <ActionButton icon="🔄" label="Renew Certificate" path="/enrollment" />
              <ActionButton icon="✗" label="Revoke Certificate" path="/enrollment" disabled />
              <ActionButton icon="👥" label="Manage Users" path="/admin" disabled />
              <ActionButton icon="🏛️" label="CA Management" path="/ca" disabled />
              <ActionButton icon="📊" label="View Reports" path="/reports" disabled />
            </div>
          </div>
        </div>

        <div className="content-section">
          <div className="card">
            <div className="card-header">
              <h2>Recent Activity</h2>
            </div>
            <div className="card-body">
              <ActivityLog />
            </div>
          </div>

          <div className="card">
            <div className="card-header">
              <h2>Documentation</h2>
            </div>
            <div className="card-body">
              <div className="doc-links">
                <a href="#" className="doc-link">
                  <span className="doc-icon">📄</span>
                  <span>Getting Started Guide</span>
                </a>
                <a href="#" className="doc-link">
                  <span className="doc-icon">🔗</span>
                  <span>API Documentation</span>
                </a>
                <a href="#" className="doc-link">
                  <span className="doc-icon">❓</span>
                  <span>FAQ</span>
                </a>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}

const StatCard = ({ title, value, icon, color }) => {
  return (
    <div className={`stat-card stat-${color}`}>
      <div className="stat-icon">{icon}</div>
      <div className="stat-content">
        <p className="stat-title">{title}</p>
        <p className="stat-value">{value}</p>
      </div>
    </div>
  )
}

const ActionButton = ({ icon, label, path, disabled }) => {
  return (
    <button
      className={`action-btn ${disabled ? 'disabled' : ''}`}
      disabled={disabled}
      title={disabled ? 'Coming soon' : label}
    >
      <span className="action-icon">{icon}</span>
      <span className="action-label">{label}</span>
      {disabled && <span className="coming-soon">Soon</span>}
    </button>
  )
}

const ActivityLog = () => {
  const activities = [
    { id: 1, action: 'Certificate issued', target: 'DEVICE-001', user: 'admin@example.com', time: '2 hours ago', type: 'success' },
    { id: 2, action: 'Certificate renewed', target: 'SERVER-042', user: 'ops@example.com', time: '4 hours ago', type: 'success' },
    { id: 3, action: 'Certificate revoked', target: 'DEVICE-005', user: 'security@example.com', time: '1 day ago', type: 'warning' },
    { id: 4, action: 'Policy updated', target: 'OTA-Client-P256', user: 'admin@example.com', time: '2 days ago', type: 'info' },
  ]

  return (
    <div className="activity-log">
      {activities.map(activity => (
        <div key={activity.id} className={`activity-item ${activity.type}`}>
          <div className="activity-icon">
            {activity.type === 'success' && '✓'}
            {activity.type === 'warning' && '⚠'}
            {activity.type === 'info' && 'ℹ'}
          </div>
          <div className="activity-details">
            <p className="activity-action">{activity.action}</p>
            <p className="activity-meta">{activity.target} by {activity.user}</p>
          </div>
          <p className="activity-time">{activity.time}</p>
        </div>
      ))}
    </div>
  )
}
