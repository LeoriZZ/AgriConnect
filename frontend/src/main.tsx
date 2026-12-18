import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import '@fontsource-variable/dm-sans'
import '@fontsource/dm-serif-display/latin-400.css'
import '@fontsource/dm-serif-display/latin-400-italic.css'
import './styles.css'
import { AuthProvider } from './features/auth/AuthContext'
import { Toasts } from './components/Feedback'
import { App } from './App'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <AuthProvider><App /><Toasts /></AuthProvider>
  </StrictMode>
)
