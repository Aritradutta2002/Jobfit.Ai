import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { useAuthStore } from './store/authStore.js'
import LandingPage from './pages/LandingPage.jsx'
import DashboardPage from './pages/DashboardPage.jsx'
import JobMatchesPage from './pages/JobMatchesPage.jsx'
import ImprovementPage from './pages/ImprovementPage.jsx'
import ResumeEditorPage from './pages/ResumeEditorPage.jsx'
import ApplicationsPage from './pages/ApplicationsPage.jsx'
import ProfilePage from './pages/ProfilePage.jsx'
import Layout from './components/ui/Layout.jsx'

function ProtectedRoute({ children }) {
  const { isAuthenticated, accessToken, user } = useAuthStore()
  // Allow if user profile exists (auto-login will refresh token)
  if (!isAuthenticated && !user) return <Navigate to="/" replace />
  return children
}

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<LandingPage />} />
        <Route path="/dashboard" element={
          <ProtectedRoute><Layout><DashboardPage /></Layout></ProtectedRoute>
        } />
        <Route path="/jobs" element={
          <ProtectedRoute><Layout><JobMatchesPage /></Layout></ProtectedRoute>
        } />
        <Route path="/improve/:resumeId/:jobId" element={
          <ProtectedRoute><Layout><ImprovementPage /></Layout></ProtectedRoute>
        } />
        <Route path="/editor" element={
          <ProtectedRoute><Layout><ResumeEditorPage /></Layout></ProtectedRoute>
        } />
        <Route path="/applications" element={
          <ProtectedRoute><Layout><ApplicationsPage /></Layout></ProtectedRoute>
        } />
        <Route path="/profile" element={
          <ProtectedRoute><Layout><ProfilePage /></Layout></ProtectedRoute>
        } />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}
