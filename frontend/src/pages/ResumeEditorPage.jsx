import { useState, useEffect } from 'react'
import { useQuery, useMutation } from '@tanstack/react-query'
import { useEditor, EditorContent } from '@tiptap/react'
import StarterKit from '@tiptap/starter-kit'
import Placeholder from '@tiptap/extension-placeholder'
import { resumeAPI, aiAPI } from '../api/client.js'
import toast from 'react-hot-toast'
import { Save, RefreshCw, Loader2, FileText, Zap, Clock } from 'lucide-react'

export default function ResumeEditorPage() {
  const [savedAt, setSavedAt]   = useState(null)
  const [rescore, setRescore]   = useState(null)
  const [jobInput, setJobInput] = useState('')

  const { data: resume, isLoading } = useQuery({
    queryKey: ['activeResume'],
    queryFn: () => resumeAPI.getActive().then(r => r.data),
  })

  const saveMutation = useMutation({
    mutationFn: ({ id, content }) => resumeAPI.update(id, content),
    onSuccess: () => {
      setSavedAt(new Date().toLocaleTimeString())
      toast.success('Resume version saved')
    },
    onError: () => toast.error('Save failed'),
  })

  const rescoreMutation = useMutation({
    mutationFn: ({ text, jobId }) => aiAPI.rescore(text, jobId),
    onSuccess: (res) => setRescore(res.data),
    onError: () => toast.error('Re-score failed'),
  })

  const editor = useEditor({
    extensions: [
      StarterKit,
      Placeholder.configure({ placeholder: 'Paste or type your resume content here…' }),
    ],
    content: '',
    editorProps: {
      attributes: {
        class: 'prose prose-invert prose-sm max-w-none min-h-[400px] focus:outline-none p-4',
      },
    },
  })

  // Load resume text into editor
  useEffect(() => {
    if (editor && resume?.extractedText && !editor.getText()) {
      editor.commands.setContent(resume.extractedText || '')
    }
  }, [editor, resume])

  const handleSave = () => {
    if (!resume?.id || !editor) return
    saveMutation.mutate({ id: resume.id, content: editor.getText() })
  }

  const handleRescore = () => {
    if (!editor || !jobInput.trim()) {
      toast.error('Enter a job ID to re-score against')
      return
    }
    rescoreMutation.mutate({ text: editor.getText(), jobId: jobInput.trim() })
  }

  if (isLoading) return (
    <div className="flex items-center justify-center h-64">
      <Loader2 size={36} className="text-brand-400 animate-spin" />
    </div>
  )

  if (!resume) return (
    <div className="glass-card p-12 text-center">
      <FileText size={40} className="mx-auto text-gray-600 mb-3" />
      <p className="text-gray-400">No resume found. Upload one from the Dashboard.</p>
    </div>
  )

  return (
    <div className="space-y-6 max-w-4xl">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="section-title">Resume Editor</h1>
          <p className="section-sub">Edit your resume and see how your match scores change in real-time</p>
        </div>
        <div className="flex items-center gap-3">
          {savedAt && (
            <span className="text-xs text-gray-500 flex items-center gap-1">
              <Clock size={12} /> Saved {savedAt}
            </span>
          )}
          <button className="btn-primary flex items-center gap-2 py-2 text-sm"
            onClick={handleSave} disabled={saveMutation.isPending}>
            {saveMutation.isPending ? <Loader2 size={14} className="animate-spin" /> : <Save size={14} />}
            Save Version
          </button>
        </div>
      </div>

      <div className="grid grid-cols-3 gap-6">
        {/* Editor panel */}
        <div className="col-span-2">
          <div className="glass-card overflow-hidden">
            {/* Toolbar */}
            <div className="border-b border-white/10 px-4 py-2 flex gap-2 flex-wrap">
              {[
                ['Bold', () => editor?.chain().focus().toggleBold().run(), editor?.isActive('bold')],
                ['Italic', () => editor?.chain().focus().toggleItalic().run(), editor?.isActive('italic')],
                ['Bullet', () => editor?.chain().focus().toggleBulletList().run(), editor?.isActive('bulletList')],
                ['H2', () => editor?.chain().focus().toggleHeading({ level: 2 }).run(), editor?.isActive('heading', { level: 2 })],
                ['H3', () => editor?.chain().focus().toggleHeading({ level: 3 }).run(), editor?.isActive('heading', { level: 3 })],
              ].map(([label, fn, active]) => (
                <button key={label}
                  className={`px-3 py-1 text-xs rounded-lg transition-all ${active ? 'bg-brand-600 text-white' : 'bg-white/5 text-gray-400 hover:bg-white/10 hover:text-white'}`}
                  onClick={fn}>{label}</button>
              ))}
            </div>
            <EditorContent editor={editor} />
          </div>
        </div>

        {/* Rescore panel */}
        <div className="space-y-4">
          <div className="glass-card p-4 space-y-3">
            <h3 className="font-semibold text-white text-sm">Re-score vs Job</h3>
            <input
              className="input-field py-2 text-sm"
              placeholder="Job ID (UUID)"
              value={jobInput}
              onChange={e => setJobInput(e.target.value)}
            />
            <button
              className="btn-primary w-full flex items-center justify-center gap-2 py-2 text-sm"
              onClick={handleRescore}
              disabled={rescoreMutation.isPending}>
              {rescoreMutation.isPending
                ? <Loader2 size={14} className="animate-spin" />
                : <Zap size={14} />
              }
              Calculate Score
            </button>

            {rescore && (
              <div className="space-y-2 pt-2 border-t border-white/10">
                <div className="text-center">
                  <div className="text-4xl font-black text-gradient">
                    {Math.round(rescore.total_score)}%
                  </div>
                  <p className="text-xs text-gray-500 mt-1">Overall match</p>
                </div>
                {[['Skills', rescore.skills_score], ['Semantic', rescore.semantic_score],
                  ['Experience', rescore.experience_score], ['Title', rescore.title_score]].map(([lbl, val]) => (
                  <div key={lbl} className="flex justify-between items-center">
                    <span className="text-xs text-gray-500">{lbl}</span>
                    <div className="flex items-center gap-2">
                      <div className="w-16 h-1.5 rounded-full bg-white/10 overflow-hidden">
                        <div className="h-full bg-brand-500 rounded-full"
                          style={{ width: `${val || 0}%` }} />
                      </div>
                      <span className="text-xs text-white w-6 text-right">{Math.round(val || 0)}</span>
                    </div>
                  </div>
                ))}
                {rescore.skill_gaps?.length > 0 && (
                  <div className="pt-2">
                    <p className="text-xs text-gray-500 mb-1">Missing:</p>
                    <div className="flex flex-wrap gap-1">
                      {rescore.skill_gaps.slice(0, 5).map(g => (
                        <span key={g} className="text-xs bg-red-500/15 text-red-400 px-2 py-0.5 rounded-full">{g}</span>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>

          <div className="glass-card p-4 space-y-2">
            <h3 className="text-sm font-semibold text-white">Resume Info</h3>
            <div className="space-y-1 text-xs text-gray-500">
              <p>Version: <span className="text-white">v{resume.version}</span></p>
              <p>Experience: <span className="text-white">{resume.experienceYears}y</span></p>
              <p>Education: <span className="text-white capitalize">{resume.educationLevel || '—'}</span></p>
              <p>Status: <span className="text-emerald-400 capitalize">{resume.processingStatus}</span></p>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
