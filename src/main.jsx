import React from 'react'
import ReactDOM from 'react-dom/client'
import App from './App'
import { initializeWeglot } from './lib/weglot'

initializeWeglot().catch((error) => {
  console.error('Failed to initialize Weglot', error)
})

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>,
)
