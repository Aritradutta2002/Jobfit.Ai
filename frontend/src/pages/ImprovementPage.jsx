import { useParams, useNavigate } from 'react-router-dom'
import { useQuery, useMutation } from '@tanstack/react-query'
import { aiAPI } from '../api/client.js'
import { ArrowLeft, Wand2, Loader2, TrendingUp, AlertTriangle, Sparkles } from 'lucide-react'

export default function ImprovementPage() {
  const { resumeId, jobId } = useParams()
  const navigate = useNavigate()

  const { data, isLoading, error } = useQuery({
    queryKey: ['improvement', resumeId, jobId],
    queryFn: () => aiAPI.getImprovement(resumeId, jobId).then(r => r.data),
  })

  const currentScore   = data?.current_score   || 0
  const projectedScore = data?.projected_score || 0
  const lift           = Math.round(projectedScore - currentScore)

  return (
    <div className="space-y-6 max-w-3xl">
      <div className="flex items-center gap-4">
        <button className="btn-ghost p-2" onClick={() => navigate(-1)}>
          <ArrowLeft size={20} />
        </button>
        <div>
          <h1 className="section-title flex items-center gap-2">
            <Wand2 size={22} className="text-brand-400" /> AI Improvement Suggestions
          </h1>
          <p className="section-sub">Gemini analysis of your resume vs this job</p>
        </div>
      </div>

      {isLoading ? (
        <div className="glass-card p-12 text-center">
          <Loader2 size={40} className="mx-auto text-brand-400 animate-spin mb-4" />
          <p className="text-gray-400">Gemini is analyzing your resume…</p>
          <p className="text-xs text-gray-600 mt-1">This takes ~5 seconds</p>
        </div>
      ) : error ? (
        <div className="glass-card p-8 text-center">
          <AlertTriangle size={32} className="mx-auto text-red-400 mb-3" />
          <p className="text-gray-400">AI analysis unavailable. Please try again.</p>
        </div>
      ) : (
        <>
          {/* Score lift card */}
          <div className="glass-card p-6">
            <p className="text-sm text-gray-400 mb-4">Score Projection</p>
            <div className="flex items-center gap-6">
              <div className="text-center">
                <p className="text-3xl font-black text-yellow-400">{Math.round(currentScore)}%</p>
                <p className="text-xs text-gray-500 mt-1">Current</p>
              </div>
              <div className="flex-1 h-2 rounded-full bg-white/10 relative overflow-hidden">
                <div className="absolute inset-y-0 left-0 bg-gradient-to-r from-yellow-500 to-emerald-500 rounded-full transition-all duration-1000"
                  style={{ width: `${currentScore}%` }} />
              </div>
              <div className="text-center">
                <p className="text-3xl font-black text-emerald-400">{Math.round(projectedScore)}%</p>
                <p className="text-xs text-gray-500 mt-1">Projected</p>
              </div>
              {lift > 0 && (
                <div className="bg-emerald-500/20 border border-emerald-500/30 text-emerald-400 px-4 py-2 rounded-xl text-center">
                  <span className="text-xl font-bold">+{lift}%</span>
                  <p className="text-xs opacity-70 mt-0.5">potential lift</p>
                </div>
              )}
            </div>
          </div>

          {/* Overall feedback */}
          {data.overall_feedback && (
            <div className="glass-card p-5 border-l-2 border-brand-500">
              <p className="text-sm text-gray-300">{data.overall_feedback}</p>
            </div>
          )}

          {/* Skill gaps */}
          {data.skill_gaps?.length > 0 && (
            <div className="glass-card p-5 space-y-3">
              <h3 className="font-semibold text-white flex items-center gap-2">
                <AlertTriangle size={16} className="text-yellow-400" /> Missing Skills
              </h3>
              <div className="flex flex-wrap gap-2">
                {data.skill_gaps.map(s => (
                  <span key={s} className="bg-red-500/15 text-red-400 border border-red-500/20 px-3 py-1 rounded-full text-sm">{s}</span>
                ))}
              </div>
            </div>
          )}

          {/* Suggested keywords */}
          {data.suggested_keywords?.length > 0 && (
            <div className="glass-card p-5 space-y-3">
              <h3 className="font-semibold text-white flex items-center gap-2">
                <Sparkles size={16} className="text-brand-400" /> Keywords to Add
              </h3>
              <div className="flex flex-wrap gap-2">
                {data.suggested_keywords.map(k => (
                  <span key={k} className="chip">{k}</span>
                ))}
              </div>
            </div>
          )}

          {/* Sections to improve */}
          {data.sections_to_improve?.length > 0 && (
            <div className="glass-card p-5 space-y-3">
              <h3 className="font-semibold text-white flex items-center gap-2">
                <TrendingUp size={16} className="text-emerald-400" /> Sections to Improve
              </h3>
              <ul className="space-y-2">
                {data.sections_to_improve.map((s, i) => (
                  <li key={i} className="flex items-start gap-2 text-sm text-gray-300">
                    <span className="mt-1 w-5 h-5 flex-shrink-0 bg-brand-600/30 rounded-full flex items-center justify-center text-xs text-brand-300 font-bold">
                      {i + 1}
                    </span>
                    {s}
                  </li>
                ))}
              </ul>
            </div>
          )}

          <button className="btn-primary flex items-center gap-2" onClick={() => navigate('/editor')}>
            <Wand2 size={16} /> Open Resume Editor to Apply Changes
          </button>
        </>
      )}
    </div>
  )
}
