import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery, useMutation } from '@tanstack/react-query'
import { aiAPI, jobAPI, resumeAPI } from '../api/client.js'
import toast from 'react-hot-toast'
import { Briefcase, MapPin, Clock, Wand2, ExternalLink, Filter, Search } from 'lucide-react'

function MatchCard({ job, resumeId, onApply }) {
  const navigate = useNavigate()
  const s = Math.round(job.total_score || job.score || 0)
  const scoreColor = s >= 85 ? 'text-emerald-400' : s >= 75 ? 'text-brand-400' : 'text-yellow-400'
  const chipColor  = s >= 85 ? 'bg-emerald-500/20 text-emerald-400 border-emerald-500/30'
                   : s >= 75 ? 'bg-brand-500/20 text-brand-400 border-brand-500/30'
                   :            'bg-yellow-500/20 text-yellow-400 border-yellow-500/30'

  const skillGaps = Array.isArray(job.skill_gaps) ? job.skill_gaps : []

  return (
    <div className="glow-card p-6 space-y-4">
      <div className="flex items-start justify-between gap-4">
        <div className="flex-1 min-w-0">
          <h3 className="text-lg font-semibold text-white truncate">{job.title}</h3>
          <p className="text-gray-400 text-sm">{job.company}</p>
          <div className="flex flex-wrap items-center gap-3 mt-2 text-xs text-gray-500">
            {job.location && <span className="flex items-center gap-1"><MapPin size={11} />{job.location}</span>}
            {job.job_type  && <span className="flex items-center gap-1"><Briefcase size={11} />{job.job_type}</span>}
            {job.posted_date && <span className="flex items-center gap-1"><Clock size={11} />
              {new Date(job.posted_date).toLocaleDateString('en', { month: 'short', day: 'numeric' })}
            </span>}
          </div>
        </div>
        <div className={`flex-shrink-0 text-center border rounded-2xl px-4 py-2 ${chipColor}`}>
          <div className={`text-2xl font-black ${scoreColor}`}>{s}%</div>
          <div className="text-xs opacity-70">match</div>
        </div>
      </div>

      {/* Score breakdown */}
      {job.skills_score != null && (
        <div className="grid grid-cols-4 gap-2">
          {[
            ['Skills', job.skills_score],
            ['Semantic', job.semantic_score],
            ['Exp', job.experience_score],
            ['Title', job.title_score],
          ].map(([lbl, val]) => (
            <div key={lbl} className="bg-white/5 rounded-lg p-2 text-center">
              <p className="text-sm font-semibold text-white">{Math.round(val || 0)}%</p>
              <p className="text-xs text-gray-500">{lbl}</p>
            </div>
          ))}
        </div>
      )}

      {/* Skill gaps */}
      {skillGaps.length > 0 && (
        <div className="flex flex-wrap gap-1.5">
          <span className="text-xs text-gray-500">Gaps:</span>
          {skillGaps.slice(0, 4).map(g => (
            <span key={g} className="text-xs bg-red-500/15 text-red-400 border border-red-500/20 px-2 py-0.5 rounded-full">{g}</span>
          ))}
        </div>
      )}

      <div className="flex gap-3">
        <button
          className="btn-primary flex-1 flex items-center justify-center gap-2 py-2 text-sm"
          onClick={() => onApply(job.id, job.apply_url)}>
          <ExternalLink size={14} /> Apply Now
        </button>
        <button
          className="btn-secondary flex items-center gap-2 py-2 px-4 text-sm"
          onClick={() => navigate(`/improve/${resumeId}/${job.id}`)}>
          <Wand2 size={14} /> Improve
        </button>
      </div>
    </div>
  )
}

export default function JobMatchesPage() {
  const [keyword, setKeyword] = useState('')
  const [page, setPage]       = useState(0)

  const { data: resumeData } = useQuery({
    queryKey: ['activeResume'],
    queryFn: () => resumeAPI.getActive().then(r => r.data),
  })

  const { data, isLoading } = useQuery({
    queryKey: ['aiMatches', page],
    queryFn: () => aiAPI.getMatches({ page, size: 12 }).then(r => r.data),
    enabled: !!resumeData,
  })

  const applyMutation = useMutation({
    mutationFn: (id) => jobAPI.apply(id),
    onSuccess: (res, jobId) => {
      const url = res.data.redirectUrl
      if (url) window.open(url, '_blank', 'noopener')
      toast.success('Redirecting to application…')
    },
    onError: () => toast.error('Could not process application'),
  })

  const jobs = (data?.content || []).filter(j =>
    !keyword || j.title.toLowerCase().includes(keyword.toLowerCase()) ||
    j.company.toLowerCase().includes(keyword.toLowerCase())
  )

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="section-title">Job Matches</h1>
          <p className="section-sub">Jobs where you score ≥75% — curated by Gemini AI</p>
        </div>
        <div className="text-sm text-gray-500">
          {data?.totalElements || 0} total matches
        </div>
      </div>

      {/* Filter bar */}
      <div className="flex gap-3">
        <div className="relative flex-1 max-w-xs">
          <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-500" />
          <input
            className="input-field pl-9 py-2 text-sm"
            placeholder="Filter by title or company…"
            value={keyword}
            onChange={e => setKeyword(e.target.value)}
          />
        </div>
      </div>

      {!resumeData ? (
        <div className="glass-card p-12 text-center">
          <Briefcase size={40} className="mx-auto text-gray-600 mb-3" />
          <p className="text-gray-400">Upload a resume on the Dashboard to start matching</p>
        </div>
      ) : isLoading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="glass-card p-6 animate-pulse h-52 bg-white/5" />
          ))}
        </div>
      ) : jobs.length === 0 ? (
        <div className="glass-card p-12 text-center">
          <p className="text-gray-400">No matches found. AI is still processing — check back soon.</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {jobs.map(job => (
              <MatchCard key={job.id} job={job} resumeId={resumeData?.id}
                onApply={(id, url) => applyMutation.mutate(id)} />
            ))}
          </div>
          {/* Pagination */}
          {data?.totalPages > 1 && (
            <div className="flex justify-center gap-2 pt-4">
              <button className="btn-secondary py-2 px-4 text-sm disabled:opacity-30"
                disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Prev</button>
              <span className="py-2 px-4 text-sm text-gray-500">
                {page + 1} / {data.totalPages}
              </span>
              <button className="btn-secondary py-2 px-4 text-sm disabled:opacity-30"
                disabled={page >= data.totalPages - 1} onClick={() => setPage(p => p + 1)}>Next →</button>
            </div>
          )}
        </>
      )}
    </div>
  )
}
