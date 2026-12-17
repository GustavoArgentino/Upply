import { useCallback, useEffect, useState } from 'react'
import { request, type ProfileDto, type User } from '../api'
import { IconResume, TitleIcon } from '../components/art/Icons'
import { OfflineArt } from '../components/art/Illustrations'
import { ResumeEditor, type Draft } from '../components/resume/ResumeEditor'
import { ResumeList } from '../components/resume/ResumeList'
import { DEFAULT_ACCENT, MAX_RESUMES, buildPrefill, type ResumeSummary } from '../lib/resume'
import { deleteResume, getResume, listResumes, resumeError } from '../lib/resumeApi'
import { useFullWidth } from '../components/Shell'
import '../resume.css'

export default function Curriculo() {
  const [items, setItems] = useState<ResumeSummary[] | null>(null)
  const [draft, setDraft] = useState<Draft | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [busyId, setBusyId] = useState<string | number | null>(null)
  const [creating, setCreating] = useState(false)
  const [loading, setLoading] = useState(true)
  useFullWidth(!!draft)

  const refresh = useCallback(async () => {
    setLoading(true)
    setError(null)
    try {
      setItems(await listResumes())
    } catch (e) {
      setItems(null)
      setError(resumeError(e, 'load'))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void refresh() }, [refresh])

  async function startNew() {
    if (items && items.length >= MAX_RESUMES) { setError(`Você atingiu o limite de ${MAX_RESUMES} currículos`); return }
    setCreating(true)
    setError(null)
    const [user, profile] = await Promise.all([
      request<User>('/api/me').catch(() => null),
      request<ProfileDto>('/api/profile').catch(() => null),
    ])
    setDraft({ id: null, title: 'Meu currículo', template: 'classico', accentColor: DEFAULT_ACCENT, content: buildPrefill(user, profile) })
    setCreating(false)
  }

  async function open(id: string | number) {
    setBusyId(id)
    setError(null)
    try {
      const r = await getResume(id)
      setDraft({ id: r.id, title: r.title, template: r.template, accentColor: r.accentColor, content: r.content })
    } catch (e) {
      setError(resumeError(e, 'load'))
    } finally {
      setBusyId(null)
    }
  }

  async function remove(id: string | number) {
    setBusyId(id)
    setError(null)
    try {
      await deleteResume(id)
      setItems((l) => (l ? l.filter((x) => x.id !== id) : l))
    } catch (e) {
      setError(resumeError(e, 'delete'))
    } finally {
      setBusyId(null)
    }
  }

  function closeEditor() {
    setDraft(null)
    void refresh()
  }

  if (draft) {
    return (
      <div className="rs-page">
        <ResumeEditor key={draft.id ?? 'novo'} initial={draft} onClose={closeEditor} />
      </div>
    )
  }

  return (
    <div className="rs-page">
      <h1 className="rs-title"><TitleIcon><IconResume /></TitleIcon>Currículo</h1>
      {error && (
        <div className="card rs-msgcard" role="alert">
          <OfflineArt width={110} className="art-inline" />
          <p className="error">{error}</p>
          <button type="button" className="btn secondary" onClick={() => void refresh()}>Tentar novamente</button>
        </div>
      )}
      {loading && !items && <p className="center" role="status">Carregando seus currículos…</p>}
      {items && (
        <ResumeList items={items} busyId={busyId} creating={creating} onNew={startNew} onOpen={open} onDelete={remove} />
      )}
    </div>
  )
}
