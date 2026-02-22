import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuthStore } from '../store/authStore.js'
import { authAPI } from '../api/client.js'
import toast from 'react-hot-toast'
import { Sparkles, ArrowRight, Upload, Zap, Target, TrendingUp, X, Loader2 } from 'lucide-react'

export default function LandingPage() {
  const [mode, setMode]       = useState(null) // 'login' | 'register'
  const [loading, setLoading] = useState(false)
  const [form, setForm]       = useState({ email: '', password: '', fullName: '' })
  const navigate              = useNavigate()
  const { setAuth }           = useAuthStore()

  const handleSubmit = async (e) => {
    e.preventDefault()
    setLoading(true)
    try {
      let res
      if (mode === 'register') {
        res = await authAPI.register(form.email, form.password, form.fullName)
      } else {
        res = await authAPI.login(form.email, form.password)
      }
      const { accessToken, user } = res.data
      setAuth(accessToken, user)
      navigate('/dashboard')
      toast.success(mode === 'register' ? 'Account created! 🎉' : 'Welcome back! 👋')
    } catch (err) {
      toast.error(err.response?.data?.error || 'Something went wrong')
    } finally {
      setLoading(false)
    }
  }

  const features = [
    { icon: Upload, title: 'Upload Resume', desc: 'PDF, DOCX, and more. AI extracts your skills instantly.', color: 'text-blue-400' },
    { icon: Zap,    title: 'AI Matching', desc: 'Gemini AI scores your fit across 100s of live jobs.', color: 'text-yellow-400' },
    { icon: Target, title: '75%+ Match Only', desc: 'Only see jobs where you genuinely have a great chance.', color: 'text-emerald-400' },
    { icon: TrendingUp, title: 'Improve Score', desc: 'AI pinpoints skill gaps and helps you land interviews.', color: 'text-purple-400' },
  ]

  return (
    <div className="min-h-screen relative overflow-hidden">
      {/* Background mesh */}
      <div className="absolute inset-0 overflow-hidden pointer-events-none">
        <div className="absolute -top-40 -right-40 w-96 h-96 bg-brand-600/20 rounded-full blur-3xl animate-float" />
        <div className="absolute top-60 -left-20 w-72 h-72 bg-purple-600/15 rounded-full blur-3xl animate-float animate-delay-200" />
        <div className="absolute bottom-20 right-1/3 w-56 h-56 bg-blue-600/15 rounded-full blur-3xl animate-float animate-delay-300" />
      </div>

      {/* Navbar */}
      <nav className="relative z-10 flex items-center justify-between px-8 py-5 border-b border-white/5">
        <div className="flex items-center gap-2">
          <div className="w-8 h-8 bg-brand-600 rounded-lg flex items-center justify-center">
            <Sparkles size={16} className="text-white" />
          </div>
          <span className="font-bold text-xl text-white">Jobfit<span className="text-gradient">.ai</span></span>
        </div>
        <div className="flex items-center gap-3">
          <button className="btn-ghost" onClick={() => setMode('login')}>Sign In</button>
          <button className="btn-primary py-2 px-5 text-sm" onClick={() => setMode('register')}>
            Get Started Free
          </button>
        </div>
      </nav>

      {/* Hero */}
      <div className="relative z-10 text-center px-4 pt-24 pb-16">
        <div className="inline-flex items-center gap-2 bg-brand-600/20 border border-brand-500/30 text-brand-300 px-4 py-1.5 rounded-full text-sm mb-8 animate-fade-in">
          <Sparkles size={14} />
          <span>Powered by Gemini AI — Free to use</span>
        </div>

        <h1 className="text-5xl md:text-7xl font-black text-white mb-6 leading-tight animate-slide-up">
          Land your dream job<br />
          <span className="text-gradient">10x faster</span>
        </h1>

        <p className="text-xl text-gray-400 max-w-2xl mx-auto mb-10 animate-slide-up animate-delay-100">
          Upload your resume. Gemini AI matches you only to jobs where you score
          <strong className="text-white"> ≥75% compatibility</strong>. No noise, just your best opportunities.
        </p>

        <div className="flex flex-col sm:flex-row gap-4 justify-center animate-slide-up animate-delay-200">
          <button
            className="btn-primary text-lg px-8 py-4 flex items-center gap-2 justify-center"
            onClick={() => setMode('register')}>
            <Upload size={20} /> Upload Resume Free
          </button>
          <button
            className="btn-secondary text-lg px-8 py-4 flex items-center gap-2 justify-center"
            onClick={() => setMode('login')}>
            Sign In <ArrowRight size={18} />
          </button>
        </div>
      </div>

      {/* Stats */}
      <div className="relative z-10 flex justify-center gap-12 pb-16">
        {[['1,200+', 'Live Jobs'], ['75%+', 'Match Threshold'], ['Free', 'Forever Plan']].map(([val, lbl]) => (
          <div key={lbl} className="text-center">
            <p className="text-3xl font-black text-gradient">{val}</p>
            <p className="text-sm text-gray-500 mt-1">{lbl}</p>
          </div>
        ))}
      </div>

      {/* Feature cards */}
      <div className="relative z-10 max-w-5xl mx-auto px-6 pb-24 grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-6">
        {features.map(({ icon: Icon, title, desc, color }) => (
          <div key={title} className="glow-card p-6 animate-fade-in">
            <div className={`mb-4 ${color}`}><Icon size={28} /></div>
            <h3 className="font-bold text-white mb-2">{title}</h3>
            <p className="text-sm text-gray-400">{desc}</p>
          </div>
        ))}
      </div>

      {/* Auth Modal */}
      {mode && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm animate-fade-in">
          <div className="glass-card p-8 w-full max-w-md relative">
            <button
              className="absolute top-4 right-4 text-gray-500 hover:text-white transition-colors"
              onClick={() => setMode(null)}>
              <X size={20} />
            </button>
            <div className="text-center mb-6">
              <h2 className="text-2xl font-bold text-white">
                {mode === 'login' ? 'Welcome back' : 'Create account'}
              </h2>
              <p className="text-gray-400 text-sm mt-1">
                {mode === 'login' ? 'Sign in to your Jobfit.ai account' : 'Start matching better jobs today'}
              </p>
            </div>
            <form onSubmit={handleSubmit} className="space-y-4">
              {mode === 'register' && (
                <input
                  id="fullName" type="text" placeholder="Full name" required
                  className="input-field"
                  value={form.fullName}
                  onChange={e => setForm({ ...form, fullName: e.target.value })}
                />
              )}
              <input
                id="email" type="email" placeholder="Email address" required
                className="input-field"
                value={form.email}
                onChange={e => setForm({ ...form, email: e.target.value })}
              />
              <input
                id="password" type="password" placeholder="Password" required
                className="input-field"
                value={form.password}
                onChange={e => setForm({ ...form, password: e.target.value })}
              />
              <button type="submit" className="btn-primary w-full flex items-center justify-center gap-2" disabled={loading}>
                {loading
                  ? <><Loader2 size={18} className="animate-spin" /> Please wait…</>
                  : mode === 'login' ? 'Sign In' : 'Create Account'
                }
              </button>
            </form>
            <p className="text-center text-gray-500 text-sm mt-4">
              {mode === 'login'
                ? (<>No account? <button className="text-brand-400 hover:text-brand-300 font-medium" onClick={() => setMode('register')}>Sign up free</button></>)
                : (<>Have an account? <button className="text-brand-400 hover:text-brand-300 font-medium" onClick={() => setMode('login')}>Sign in</button></>)
              }
            </p>
          </div>
        </div>
      )}
    </div>
  )
}
