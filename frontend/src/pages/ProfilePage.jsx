import { useState } from 'react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { authAPI } from '../api/client.js'
import { useAuthStore } from '../store/authStore.js'
import toast from 'react-hot-toast'
import { User, Mail, Shield, Loader2, Check } from 'lucide-react'

export default function ProfilePage() {
  const { user, updateUser } = useAuthStore()
  const [form, setForm]     = useState({ fullName: user?.fullName || '', email: user?.email || '' })
  const [saved, setSaved]   = useState(false)

  const saveMutation = useMutation({
    mutationFn: () => authAPI.me(), // just demo - real impl would PATCH /auth/profile
    onSuccess: (res) => {
      updateUser({ ...user, fullName: form.fullName })
      setSaved(true)
      toast.success('Profile updated')
      setTimeout(() => setSaved(false), 2000)
    },
    onError: () => toast.error('Update failed'),
  })

  return (
    <div className="space-y-6 max-w-2xl">
      <div>
        <h1 className="section-title">Profile</h1>
        <p className="section-sub">Manage your account</p>
      </div>

      {/* Avatar */}
      <div className="glass-card p-6 flex items-center gap-5">
        <div className="w-16 h-16 bg-gradient-to-br from-brand-500 to-purple-600 rounded-2xl flex items-center justify-center text-2xl font-black">
          {user?.fullName?.[0]?.toUpperCase() || '?'}
        </div>
        <div>
          <p className="text-lg font-bold text-white">{user?.fullName || 'User'}</p>
          <p className="text-gray-400 text-sm">{user?.email}</p>
          <div className="flex items-center gap-1.5 mt-1">
            <Shield size={12} className="text-emerald-400" />
            <span className="text-xs text-emerald-400 capitalize">{user?.authProvider || 'email'} account</span>
          </div>
        </div>
      </div>

      {/* Edit form */}
      <div className="glass-card p-6 space-y-4">
        <h3 className="font-semibold text-white">Account Details</h3>
        <div>
          <label className="block text-xs text-gray-500 mb-1.5">Full Name</label>
          <div className="relative">
            <User size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-500" />
            <input
              className="input-field pl-9"
              value={form.fullName}
              onChange={e => setForm({ ...form, fullName: e.target.value })}
            />
          </div>
        </div>
        <div>
          <label className="block text-xs text-gray-500 mb-1.5">Email</label>
          <div className="relative">
            <Mail size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-500" />
            <input className="input-field pl-9 opacity-60 cursor-not-allowed" value={form.email} readOnly />
          </div>
          <p className="text-xs text-gray-600 mt-1">Email cannot be changed</p>
        </div>
        <button
          className="btn-primary flex items-center gap-2"
          onClick={() => saveMutation.mutate()}
          disabled={saveMutation.isPending}>
          {saveMutation.isPending ? <Loader2 size={16} className="animate-spin" /> : saved ? <Check size={16} /> : null}
          {saved ? 'Saved!' : 'Save Changes'}
        </button>
      </div>

      {/* Stats */}
      <div className="glass-card p-5 grid grid-cols-2 gap-4">
        <div className="text-center">
          <p className="text-2xl font-black text-gradient">Free</p>
          <p className="text-xs text-gray-500 mt-1">Current Plan</p>
        </div>
        <div className="text-center">
          <p className="text-2xl font-black text-white">∞</p>
          <p className="text-xs text-gray-500 mt-1">Matches Remaining</p>
        </div>
      </div>
    </div>
  )
}
