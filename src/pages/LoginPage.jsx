import React, { useState } from 'react'
import { useAuth } from '../contexts/AuthContext'
import { useNavigate } from 'react-router-dom'
import { LanguageSwitcher } from '../components/LanguageSwitcher'
import './LoginPage.css'

export const LoginPage = () => {
  const { login, verifyMfa, mfaRequired, challengeId } = useAuth()
  const navigate = useNavigate()

  const [step, setStep] = useState('login') // 'login' or 'mfa'
  const [formData, setFormData] = useState({
    username: '',
    password: '',
    tenant: 'OEM-A'
  })
  const [mfaData, setMfaData] = useState({
    method: 'totp',
    code: ''
  })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [mfaMethods, setMfaMethods] = useState([])

  const handleLoginSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)

    // Store credentials for MFA step
    localStorage.setItem('tenant', formData.tenant)
    localStorage.setItem('username', formData.username)

    const result = await login(
      formData.username,
      formData.password,
      formData.tenant
    )

    if (result.success) {
      setMfaMethods(result.mfaMethods || ['totp'])
      setStep('mfa')
    } else {
      setError(result.error)
    }
    setLoading(false)
  }

  const handleMfaSubmit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)

    // Get challengeId from localStorage if not available from context
    const storedChallengeId = localStorage.getItem('challengeId') || challengeId

    console.log('MFA Submit Debug:', {
      storedChallengeId,
      method: mfaData.method,
      code: mfaData.code,
      fromContext: challengeId,
      fromStorage: localStorage.getItem('challengeId')
    })

    if (!storedChallengeId) {
      setError('Challenge ID missing. Please login again.')
      setLoading(false)
      return
    }

    try {
      const result = await verifyMfa(storedChallengeId, mfaData.method, mfaData.code)

      console.log('MFA Result:', result)

      if (result.success) {
        navigate('/dashboard')
      } else {
        setError(result.error)
      }
    } catch (error) {
      console.error('MFA Error:', error)
      setError('An unexpected error occurred during MFA verification')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="login-page">
      <div className="login-page-toolbar">
        <LanguageSwitcher />
      </div>
      <div className="login-container">
        <div className="login-header">
          <h1>PKI & KMS Portal</h1>
          <p>Automotive OTA Security Management</p>
        </div>

        {step === 'login' ? (
          <form onSubmit={handleLoginSubmit} className="login-form">
            <div className="form-group">
              <label htmlFor="tenant">Organization *</label>
              <select
                id="tenant"
                value={formData.tenant}
                onChange={(e) =>
                  setFormData({ ...formData, tenant: e.target.value })
                }
                required
              >
                <option value="OEM-A">OEM-A (HISOL)</option>
                <option value="OEM-B">OEM-B</option>
                <option value="OEM-C">OEM-C</option>
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="username">Email / Username *</label>
              <input
                id="username"
                type="text"
                placeholder="admin@example.com"
                value={formData.username}
                onChange={(e) =>
                  setFormData({ ...formData, username: e.target.value })
                }
                required
              />
            </div>

            <div className="form-group">
              <label htmlFor="password">Password *</label>
              <input
                id="password"
                type="password"
                placeholder="••••••••"
                value={formData.password}
                onChange={(e) =>
                  setFormData({ ...formData, password: e.target.value })
                }
                required
              />
            </div>

            {error && <div className="error-message">{error}</div>}

            <button
              type="submit"
              className="btn btn-primary btn-block"
              disabled={loading}
            >
              {loading ? 'Logging in...' : 'Login'}
            </button>

            <div className="login-footer">
              <p>
                Demo Credentials: admin@example.com / password123
              </p>
            </div>
          </form>
        ) : (
          <form onSubmit={handleMfaSubmit} className="login-form">
            <div className="mfa-header">
              <h2>Multi-Factor Authentication</h2>
              <p>Enter the code from your authenticator app</p>
            </div>

            <div className="form-group">
              <label htmlFor="method">Authentication Method *</label>
              <select
                id="method"
                value={mfaData.method}
                onChange={(e) =>
                  setMfaData({ ...mfaData, method: e.target.value })
                }
              >
                {mfaMethods.includes('totp') && (
                  <option value="totp">
                    TOTP (Google Authenticator / Authy)
                  </option>
                )}
                {mfaMethods.includes('fido2') && (
                  <option value="fido2">FIDO2 / WebAuthn</option>
                )}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="code">Authentication Code *</label>
              <input
                id="code"
                type="text"
                placeholder="000000"
                maxLength="6"
                value={mfaData.code}
                onChange={(e) =>
                  setMfaData({ ...mfaData, code: e.target.value })
                }
                required
              />
              <small>Enter the 6-digit code from your authenticator</small>
            </div>

            {error && <div className="error-message">{error}</div>}

            <button
              type="submit"
              className="btn btn-primary btn-block"
              disabled={loading}
            >
              {loading ? 'Verifying...' : 'Verify & Login'}
            </button>

            <button
              type="button"
              className="btn btn-secondary btn-block"
              onClick={() => {
                setStep('login')
                setError('')
                setMfaData({ method: 'totp', code: '' })
              }}
            >
              Back to Login
            </button>
          </form>
        )}
      </div>
    </div>
  )
}
