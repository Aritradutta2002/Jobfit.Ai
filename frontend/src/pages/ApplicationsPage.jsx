import { History, ExternalLink, Clock, CheckCircle } from 'lucide-react'

// Applications are stored locally after apply redirects (no backend tracking needed for MVP)
export default function ApplicationsPage() {
  const apps = JSON.parse(localStorage.getItem('jobfit-applications') || '[]')

  return (
    <div className="space-y-6">
      <div>
        <h1 className="section-title">Applications</h1>
        <p className="section-sub">Jobs you've applied to via Jobfit.ai</p>
      </div>

      {apps.length === 0 ? (
        <div className="glass-card p-12 text-center">
          <History size={40} className="mx-auto text-gray-600 mb-3" />
          <p className="text-gray-400">No applications yet. Apply to a matched job to track it here.</p>
        </div>
      ) : (
        <div className="space-y-3">
          {apps.map((app, i) => (
            <div key={i} className="glow-card p-5 flex items-center justify-between">
              <div>
                <p className="font-semibold text-white">{app.title}</p>
                <p className="text-sm text-gray-400">{app.company}</p>
                <span className="text-xs text-gray-500 flex items-center gap-1 mt-1">
                  <Clock size={11} /> {new Date(app.appliedAt).toLocaleDateString()}
                </span>
              </div>
              <div className="flex items-center gap-3">
                <span className="score-high">Applied</span>
                {app.applyUrl && (
                  <a href={app.applyUrl} target="_blank" rel="noopener noreferrer"
                    className="btn-ghost p-2 text-gray-400 hover:text-white">
                    <ExternalLink size={16} />
                  </a>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
