import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { MotionConfig } from 'motion/react'
import { HomePage } from './pages/HomePage'
import { SiteLayout } from './layouts/SiteLayout'
import { AuthProvider } from './features/auth/AuthContext'
import '@fontsource-variable/dm-sans'
import '@fontsource/dm-serif-display/latin-400.css'
import '@fontsource/dm-serif-display/latin-400-italic.css'
import './styles.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <MotionConfig reducedMotion="user">
      <AuthProvider><SiteLayout><HomePage /></SiteLayout></AuthProvider>
    </MotionConfig>
  </StrictMode>,
)
