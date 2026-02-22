import { useCallback, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useDropzone } from 'react-dropzone'
import { resumeAPI, aiAPI } from '../api/client.js'
import { useAuthStore } from '../store/authStore.js'
import toast from 'react-hot-toast'
import {
  Upload, FileText, Zap, Briefcase, TrendingUp,
  CheckCircle2, Clock, AlertCircle, Loader2
} from 'lucide-react'

function ScoreRing({ score, size = 80 }) {
  const r   = (size / 2) - 6
  const circ = 2 * Math.PI * r
  const off  = circ - (score / 100) * circ
  const color = score >= 75 ? '#10b981' : score >= 50 ? '#f59e0b' : '#ef4444'
  return (
    <svg width={size} height={size} className="-rotate-90">
      <circle cx={size/2} cy={size/2} r={r} fill="none" stroke="#2d2d4e" strokeWidth={6} />
      <circle cx={size/2} cy={size/2} r={r} fill="none" stroke={color} strokeWidth={6}
        strokeDasharray={circ} strokeDashoffset={off}
        strokeLinecap="round" style={{ transition: 'stroke-dashoffset 1.2s ease-out' }} />
      <text x="50%" y="50%" textAnchor="middle" dy="0.35em" className="rotate-90 fill-white text-sm font-bold"
        style={{ fontSize: 14, fontWeight: 700, fill: '#fff', transform: 'rotate(90deg)', transformOrigin: 'center' }}>
      </text>
    </svg>
  )
}

function StatusBadge({ status }) {
  const map = {
    pending:    { label: 'Processing', icon: Clock,         cls: 'bg-yellow-500/20 text-yellow-400 border-yellow-500/30' },
    processing: { label: 'AI Parsing', icon: Loader2,       cls: 'bg-blue-500/20 text-blue-400 border-blue-500/30' },
    parsed:     { label: 'Parsed',     icon: CheckCircle2,  cls: 'bg-brand-500/20 text-brand-400 border-brand-500/30' },
    matched:    { label: 'Matched!',   icon: CheckCircle2,  cls: 'bg-emerald-500/20 text-emerald-400 border-emerald-500/30' },
    failed:     { label: 'Failed',     icon: AlertCircle,   cls: 'bg-red-500/20 text-red-400 border-red-500/30' },
  }
  const { label, icon: Icon, cls } = map[status] || map.pending
  const spin = status === 'processing'
  return (
    <span className={`inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-sm border font-medium ${cls}`}>
      <Icon size={14} className={spin ? 'animate-spin' : ''} /> {label}
    </span>
  )
}

export default function DashboardPage() {
  const { user } = useAuthStore()
  const navigate  = useNavigate()
  const qc        = useQueryClient()

  const { data: resumeData } = useQuery({
    queryKey: ['activeResume'],
    queryFn: () => resumeAPI.getActive().then(r => r.data),
  })

  const { data: matchData } = useQuery({
    queryKey: ['aiMatches'],
    queryFn: () => aiAPI.getMatches({ page: 0, size: 5 }).then(r => r.data),
    enabled: !!resumeData,
  })

  const uploadMutation = useMutation({
    mutationFn: (file) => resumeAPI.upload(file),
    onSuccess: () => {
      toast.success('Resume uploaded! AI processing started…')
      qc.invalidateQueries({ queryKey: ['activeResume'] })
      qc.invalidateQueries({ queryKey: ['aiMatches'] })
    },
    onError: (err) => toast.error(err.response?.data?.error || 'Upload failed'),
  })

  const onDrop = useCallback((accepted) => {
    if (accepted[0]) uploadMutation.mutate(accepted[0])
  }, [uploadMutation])

  const { getRootProps, getInputProps, isDragActive } = useDropzone({
    onDrop,
    accept: {
      'application/pdf': ['.pdf'],
      'application/msword': ['.doc'],
      'application/vnd.openxmlformats-officedocument.wordprocessingml.document': ['.docx'],
      'text/plain': ['.txt'],
    },
    maxFiles: 1,
    maxSize: 10 * 1024 * 1024,
  })

  const topMatches = matchData?.content?.slice(0, 3) || []

  return (
    <div className="space-y-8">
      {/* Header */}
      <div className="animate-fade-in">
        <h1 className="text-3xl font-black text-white">
          Welcome back, <span className="text-gradient">{user?.fullName?.split(' ')[0] || 'there'}</span> 👋
        </h1>
        <p className="text-gray-400 mt-1">Your AI job matching dashboard</p>
      </div>

      {/* Stats row */}
      <div className="grid grid-cols-3 gap-4 animate-slide-up">
        {[
          { label: 'Total Matches', value: matchData?.totalElements ?? '—', icon: Briefcase, color: 'text-blue-400' },
          { label: 'Best Score', value: topMatches[0]?.total_score ? `${Math.round(topMatches[0].total_score)}%` : '—', icon: TrendingUp, color: 'text-emerald-400' },
          { label: 'Resume Version', value: resumeData?.version ?? '—', icon: FileText, color: 'text-purple-400' },
        ].map(({ label, value, icon: Icon, color }) => (
          <div key={label} className="glow-card p-5 flex items-center gap-4">
            <div className={`p-3 rounded-xl bg-white/5 ${color}`}><Icon size={22} /></div>
            <div>
              <p className="text-2xl font-bold text-white">{value}</p>
              <p className="text-xs text-gray-500">{label}</p>
            </div>
          </div>
        ))}
      </div>

      <div className="grid grid-cols-5 gap-6">
        {/* Upload zone */}
        <div className="col-span-2 space-y-4">
          <div className="section-title">Resume</div>
          {resumeData ? (
            <div className="glass-card p-5 space-y-3">
              <div className="flex items-start justify-between">
                <div>
                  <p className="text-sm font-semibold text-white">{resumeData.fileName || 'Uploaded Resume'}</p>
                  <p className="text-xs text-gray-500 mt-0.5">v{resumeData.version} · {resumeData.experienceYears}y exp</p>
                </div>
                <StatusBadge status={resumeData.processingStatus} />
              </div>
              {resumeData.processingStatus === 'matched' && (
                <p className="text-xs text-emerald-400 flex items-center gap-1">
                  <CheckCircle2 size={12} /> AI matching complete
                </p>
              )}
            </div>
          ) : null}

          <div
            {...getRootProps()}
            className={`glass-card p-8 text-center cursor-pointer transition-all duration-300 border-2 border-dashed
              ${isDragActive ? 'border-brand-500 bg-brand-500/10' : 'border-white/10 hover:border-brand-500/50 hover:bg-white/5'}`}>
            <input {...getInputProps()} />
            {uploadMutation.isPending
              ? <Loader2 size={36} className="mx-auto text-brand-400 animate-spin mb-3" />
              : <Upload size={36} className="mx-auto text-gray-500 mb-3" />
            }
            <p className="text-sm font-medium text-white">
              {isDragActive ? 'Drop it here…' : uploadMutation.isPending ? 'Uploading…' : 'Drop resume here'}
            </p>
            <p className="text-xs text-gray-500 mt-1">PDF, DOCX, DOC, TXT — max 10MB</p>
          </div>
        </div>

        {/* Top matches */}
        <div className="col-span-3 space-y-4">
          <div className="flex items-center justify-between">
            <div className="section-title">Top Matches</div>
            <button className="text-sm text-brand-400 hover:text-brand-300" onClick={() => navigate('/jobs')}>
              View all →
            </button>
          </div>
          {topMatches.length === 0 ? (
            <div className="glass-card p-8 text-center">
              <Zap size={40} className="mx-auto text-gray-600 mb-3" />
              <p className="text-gray-400">Upload your resume to start matching</p>
              <p className="text-xs text-gray-600 mt-1">AI will find your best-fit jobs automatically</p>
            </div>
          ) : (
            <div className="space-y-3">
              {topMatches.map((job) => (
                <div key={job.id} className="glow-card p-4 flex items-center justify-between cursor-pointer"
                  onClick={() => navigate('/jobs')}>
                  <div className="flex-1 min-w-0">
                    <p className="font-semibold text-white truncate">{job.title}</p>
                    <p className="text-sm text-gray-400 truncate">{job.company} · {job.location}</p>
                    {job.skill_gaps?.length > 0 && (
                      <p className="text-xs text-yellow-400 mt-1">
                        Missing: {job.skill_gaps.slice(0, 2).join(', ')}
                      </p>
                    )}
                  </div>
                  <div className="ml-4 flex-shrink-0 text-center">
                    <div className={`text-2xl font-black ${job.total_score >= 85 ? 'text-emerald-400' : 'text-brand-400'}`}>
                      {Math.round(job.total_score)}%
                    </div>
                    <p className="text-xs text-gray-500">match</p>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
