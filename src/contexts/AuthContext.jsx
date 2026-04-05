import React, { createContext, useContext, useState, useEffect } from 'react'
import axios from 'axios'

const AuthContext = createContext(null)

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(true)
  const [mfaRequired, setMfaRequired] = useState(false)
  const [challengeId, setChallengeId] = useState(null)

  useEffect(() => {
    // Check if user is already logged in
    const token = localStorage.getItem('accessToken')
    const storedChallengeId = localStorage.getItem('challengeId')
    if (token) {
      setUser(JSON.parse(localStorage.getItem('user')))
    }
    if (storedChallengeId) {
      setChallengeId(storedChallengeId)
    }
    setLoading(false)
  }, [])

  const login = async (username, password, tenant) => {
    try {
      const response = await axios.post('/ui/auth/login', {
        username,
        password,
        tenant
      })

      const { ChallengeId, mfaMethods, expiresInSeconds } = response.data
      setMfaRequired(true)
      setChallengeId(ChallengeId)
      localStorage.setItem('challengeId', ChallengeId)

      return { success: true, mfaMethods, expiresInSeconds }
    } catch (error) {
      return {
        success: false,
        error: error.response?.data?.message || 'Login failed'
      }
    }
  }

  const verifyMfa = async (challengeId, method, code) => {
    try {
      const response = await axios.post('/ui/auth/mfa/verify', {
        challengeId,
        method,
        code
      })

      const { accessToken, refreshToken, expiresIn, roles } = response.data

      const userData = {
        roles,
        tenant: localStorage.getItem('tenant'),
        username: localStorage.getItem('username')
      }

      localStorage.setItem('accessToken', accessToken)
      localStorage.setItem('refreshToken', refreshToken)
      localStorage.setItem('user', JSON.stringify(userData))

      setUser(userData)
      setMfaRequired(false)

      return { success: true }
    } catch (error) {
      return {
        success: false,
        error: error.response?.data?.message || 'MFA verification failed'
      }
    }
  }

  const logout = () => {
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('user')
    localStorage.removeItem('tenant')
    localStorage.removeItem('username')
    localStorage.removeItem('challengeId')
    setUser(null)
    setMfaRequired(false)
    setChallengeId(null)
  }

  const value = {
    user,
    loading,
    mfaRequired,
    challengeId,
    login,
    verifyMfa,
    logout,
    isAuthenticated: !!user
  }

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => {
  const context = useContext(AuthContext)
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return context
}
