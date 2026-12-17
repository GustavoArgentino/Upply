import { useEffect, useId, useMemo, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import {
  DEFAULT_ACCENT, HEX_RE, LIMITS, MAX_CONTENT_BYTES, MAX_TITLE, NO_EXPERIENCE_IDEAS, PALETTE, TEMPLATES,
  contentBytes, newId, type ResumeContent, type ResumeInput, type TemplateId,
} from '../../lib/resume'
import { createResume, resumeError, updateResume } from '../../lib/resumeApi'
import { AnalysisPanel } from './AnalysisPanel'
import { ItemCard, Section, TagInput, TextArea, TextField } from './Fields'
import { ResumePreview } from './ResumePreview'

export interface Draft {
  id: string | number | null
  title: string
  template: TemplateId
  accentColor: string
  content: ResumeContent
}

interface Props {
  initial: Draft
  onClose: () => void
}

const SKILL_SUGGESTIONS = ['Comunicação', 'Trabalho em equipe', 'Organização', 'Pacote Office', 'Internet e redes sociais', 'Atendimento ao público', 'Responsabilidade', 'Proatividade']
const LANG_LEVELS = ['Básico', 'Intermediário', 'Avançado', 'Fluente', 'Nativo']

const snap = (d: { title: string; template: string; accent: string; content: ResumeContent }) => JSON.stringify(d)

export function ResumeEditor({ initial, onClose }: Props) {
  const [id, setId] = useState(initial.id)
  const [title, setTitle] = useState(initial.title)
  const [template, setTemplate] = useState<TemplateId>(initial.template)
  const [accent, setAccent] = useState(initial.accentColor)
  const [hexDraft, setHexDraft] = useState(initial.accentColor)
  const [content, setContent] = useState<ResumeContent>(initial.content)
  const [saved, setSaved] = useState(() => (initial.id == null ? '' : snap({ title: initial.title, template: initial.template, accent: initial.accentColor, content: initial.content })))
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [okMsg, setOkMsg] = useState<string | null>(null)
  const [tab, setTab] = useState<'edit' | 'preview'>('edit')
  const [confirmLeave, setConfirmLeave] = useState(false)
  const headingRef = useRef<HTMLHeadingElement>(null)
  const uid = useId()

  const current = snap({ title, template, accent, content })
  const dirty = current !== saved
  const bytes = useMemo(() => contentBytes(content), [content])

  useEffect(() => { headingRef.current?.focus() }, [])

  // Durante a impressão o título da aba vira o nome do arquivo sugerido: "Curriculo - Nome".
  const printName = content.personal.name.trim()
  const printNameRef = useRef(printName)
  printNameRef.current = printName
  useEffect(() => {
    let original: string | null = null
    const before = () => {
      if (original === null) original = document.title
      const n = printNameRef.current.replace(/[\\/:*?"<>|]/g, ' ').replace(/\s+/g, ' ').trim()
      document.title = n ? `Curriculo - ${n}` : 'Curriculo'
    }
    const after = () => {
      if (original !== null) document.title = original
      original = null
    }
    window.addEventListener('beforeprint', before)
    window.addEventListener('afterprint', after)
    return () => {
      window.removeEventListener('beforeprint', before)
      window.removeEventListener('afterprint', after)
      after()
    }
  }, [])

  useEffect(() => {
    document.body.classList.add('rs-printing')
    return () => document.body.classList.remove('rs-printing')
  }, [])

  useEffect(() => {
    if (!dirty) return
    const h = (e: BeforeUnloadEvent) => { e.preventDefault(); e.returnValue = '' }
    window.addEventListener('beforeunload', h)
    return () => window.removeEventListener('beforeunload', h)
  }, [dirty])

  const set = (patch: Partial<ResumeContent>) => setContent((c) => ({ ...c, ...patch }))
  const setPersonal = (patch: Partial<ResumeContent['personal']>) => setContent((c) => ({ ...c, personal: { ...c.personal, ...patch } }))
  function upd<K extends 'education' | 'experiences' | 'languages' | 'courses'>(k: K, itemId: string, patch: Partial<ResumeContent[K][number]>) {
    setContent((c) => ({ ...c, [k]: (c[k] as { id: string }[]).map((x) => (x.id === itemId ? { ...x, ...patch } : x)) }))
  }
  function del<K extends 'education' | 'experiences' | 'languages' | 'courses'>(k: K, itemId: string) {
    setContent((c) => ({ ...c, [k]: (c[k] as { id: string }[]).filter((x) => x.id !== itemId) }))
  }

  function chooseHex(v: string) {
    setHexDraft(v)
    if (HEX_RE.test(v)) setAccent(v.toLowerCase())
  }
  const hexInvalid = hexDraft !== '' && !HEX_RE.test(hexDraft)

  async function save() {
    setError(null)
    setOkMsg(null)
    const t = title.trim()
    if (!t) { setError('Dê um nome ao currículo para encontrá-lo depois (campo "Nome do currículo").'); return }
    if (!HEX_RE.test(accent)) { setError('A cor de destaque precisa estar no formato #RRGGBB.'); return }
    if (bytes > MAX_CONTENT_BYTES) { setError('O currículo ficou grande demais (limite de 64 KB). Resuma alguns textos.'); return }
    const body: ResumeInput = { title: t.slice(0, MAX_TITLE), template, accentColor: accent, content }
    const sent = snap({ title, template, accent, content })
    setSaving(true)
    try {
      if (id == null) {
        const r = await createResume(body)
        setId(r.id)
      } else {
        await updateResume(id, body)
      }
      setSaved(sent)
      setOkMsg('Currículo salvo com sucesso.')
    } catch (e) {
      setError(resumeError(e, 'save'))
    } finally {
      setSaving(false)
    }
  }

  function back() {
    if (dirty) setConfirmLeave(true)
    else onClose()
  }

  const c = content
  const preview = <ResumePreview content={c} template={template} accent={accent} />

  return (
    <div className="rs-editor">
      <div className="rs-topbar">
        <button type="button" className="btn secondary" onClick={back}>Meus currículos</button>
        <div className="rs-status" role="status" aria-live="polite">
          {saving ? 'Salvando…' : dirty ? <span className="rs-dirty">Alterações não salvas</span> : id != null ? <span className="rs-clean">Tudo salvo</span> : null}
        </div>
        <div className="actions">
          <button type="button" className="btn secondary" onClick={() => window.print()}>Baixar PDF</button>
          <button type="button" className="btn" onClick={save} disabled={saving || (!dirty && id != null)}>{saving ? 'Salvando…' : 'Salvar'}</button>
        </div>
      </div>

      {confirmLeave && (
        <div className="rs-banner" role="alertdialog" aria-labelledby={`${uid}-lt`}>
          <p id={`${uid}-lt`}><strong>Você tem alterações não salvas.</strong> Se sair agora, elas serão perdidas.</p>
          <div className="actions">
            <button type="button" className="btn secondary" onClick={() => setConfirmLeave(false)} autoFocus>Continuar editando</button>
            <button type="button" className="btn danger" onClick={onClose}>Sair sem salvar</button>
          </div>
        </div>
      )}
      {error && <p role="alert" className="rs-msg err">{error}</p>}
      {okMsg && !dirty && <p role="status" className="rs-msg ok">{okMsg}</p>}

      <AnalysisPanel content={content} />

      <div className="rs-tabs" role="tablist" aria-label="Alternar entre editar e prévia">
        <button type="button" role="tab" id={`${uid}-t1`} aria-selected={tab === 'edit'} aria-controls={`${uid}-p1`} className={tab === 'edit' ? 'on' : ''} onClick={() => setTab('edit')}>Editar</button>
        <button type="button" role="tab" id={`${uid}-t2`} aria-selected={tab === 'preview'} aria-controls={`${uid}-p2`} className={tab === 'preview' ? 'on' : ''} onClick={() => setTab('preview')}>Prévia</button>
      </div>

      <div className={`rs-split show-${tab}`}>
        <div className="card rs-form" id={`${uid}-p1`} role="tabpanel" aria-labelledby={`${uid}-t1`}>
          <h2 tabIndex={-1} ref={headingRef}>{id == null ? 'Novo currículo' : 'Editar currículo'}</h2>
          <p className="muted">Preencha no seu ritmo. Nada aqui é obrigatório, escreva só o que fizer sentido para você.</p>

          <TextField label="Nome do currículo" value={title} onChange={setTitle} maxLength={MAX_TITLE} placeholder="Ex.: Currículo para estágio" hint="Só você vê este nome. Ele não aparece no currículo." />

          <Section title="Modelo e cor" intro="Escolha o visual do seu currículo. Você pode trocar quando quiser.">
            <div className="choices" role="radiogroup" aria-label="Modelo">
              {TEMPLATES.map((t) => (
                <label key={t.id} className={`choice rs-tpl${template === t.id ? ' on' : ''}`}>
                  <input type="radio" name={`${uid}-tpl`} checked={template === t.id} onChange={() => setTemplate(t.id)} />
                  <span><strong>{t.label}</strong><small>{t.desc}</small></span>
                </label>
              ))}
            </div>
            <div className="rs-field">
              <span className="rs-lbl" id={`${uid}-cor`}>Cor de destaque</span>
              <div className="rs-palette" role="group" aria-labelledby={`${uid}-cor`}>
                {PALETTE.map((p) => (
                  <button type="button" key={p.hex} className={`rs-swatch${accent === p.hex ? ' on' : ''}`} style={{ background: p.hex }}
                    aria-label={p.name} aria-pressed={accent === p.hex} title={p.name} onClick={() => chooseHex(p.hex)} />
                ))}
              </div>
              <div className="row rs-hexrow">
                <label className="rs-inline" htmlFor={`${uid}-pick`}>Cor livre</label>
                <input id={`${uid}-pick`} type="color" className="rs-color" value={HEX_RE.test(accent) ? accent : DEFAULT_ACCENT} onChange={(e) => chooseHex(e.target.value)} />
                <label className="rs-inline" htmlFor={`${uid}-hex`}>Código hex</label>
                <input id={`${uid}-hex`} className="rs-hex" value={hexDraft} maxLength={7} spellCheck={false} placeholder="#861bee"
                  aria-invalid={hexInvalid} aria-describedby={`${uid}-hexh`} onChange={(e) => chooseHex(e.target.value.trim())} />
              </div>
              <p id={`${uid}-hexh`} className={hexInvalid ? 'error' : 'hint'}>
                {hexInvalid ? 'Use o formato #RRGGBB, por exemplo #861bee. Enquanto isso, mantemos a última cor válida.' : 'Formato #RRGGBB, por exemplo #861bee.'}
              </p>
            </div>
          </Section>

          <Section title="Dados pessoais">
            <TextField label="Nome completo" value={c.personal.name} onChange={(v) => setPersonal({ name: v })} maxLength={120} autoComplete="name" />
            <TextField label="E-mail" type="email" inputMode="email" value={c.personal.email} onChange={(v) => setPersonal({ email: v })} maxLength={160} autoComplete="email" hint="Prefira um e-mail simples, com seu nome." />
            <TextField label="Telefone / WhatsApp" type="tel" inputMode="tel" value={c.personal.phone} onChange={(v) => setPersonal({ phone: v })} maxLength={40} autoComplete="tel" placeholder="(11) 90000-0000" />
            <TextField label="Cidade e estado" value={c.personal.city} onChange={(v) => setPersonal({ city: v })} maxLength={100} autoComplete="address-level2" placeholder="São Paulo, SP" />
            <TagInput label="Links (LinkedIn, portfólio…)" items={c.personal.links} onChange={(v) => setPersonal({ links: v })} max={LIMITS.links} maxLength={200} placeholder="linkedin.com/in/seu-nome" />
          </Section>

          <Section title="Objetivo ou resumo" intro="Em duas ou três frases, conte quem você é e o que busca.">
            <TextArea label="Seu resumo" value={c.summary} onChange={(v) => set({ summary: v })} maxLength={1200} rows={4}
              placeholder="Ex.: Estudante do ensino médio, organizada e com facilidade de aprender, em busca de uma vaga de jovem aprendiz na área administrativa." />
          </Section>

          <Section title="Formação" intro="Escola, curso técnico, faculdade. Inclua o que está cursando.">
            {c.education.map((e, i) => (
              <ItemCard key={e.id} title={`Formação ${i + 1}`} onRemove={() => del('education', e.id)}>
                <TextField label="Instituição" value={e.institution} onChange={(v) => upd('education', e.id, { institution: v })} />
                <TextField label="Curso ou área" value={e.course} onChange={(v) => upd('education', e.id, { course: v })} />
                <TextField label="Nível" value={e.level} onChange={(v) => upd('education', e.id, { level: v })} maxLength={80} placeholder="Ensino médio, técnico, superior…" />
                <div className="rs-two">
                  <TextField label="Início" value={e.start} onChange={(v) => upd('education', e.id, { start: v })} maxLength={30} placeholder="2023" />
                  <TextField label="Fim ou previsão" value={e.end} onChange={(v) => upd('education', e.id, { end: v })} maxLength={30} placeholder="2026 ou Em andamento" />
                </div>
              </ItemCard>
            ))}
            <button type="button" className="btn secondary rs-add" disabled={c.education.length >= LIMITS.education}
              onClick={() => set({ education: [...c.education, { id: newId(), institution: '', course: '', level: '', start: '', end: '' }] })}>+ Adicionar formação</button>
          </Section>

          <Section title="Experiências" intro="Trabalhos, estágios, projetos e atividades. Tudo o que você fez conta.">
            <label className="choice rs-check">
              <input type="checkbox" checked={c.noExperience} onChange={(e) => set({ noExperience: e.target.checked })} />
              <span>Ainda não tenho experiência formal</span>
            </label>
            {c.noExperience && (
              <div className="rs-tip" role="note">
                <p><strong>Tudo bem, todo mundo começa de algum lugar.</strong> Você pode listar vivências que mostram o que você sabe fazer:</p>
                <div className="rs-sugg">
                  {NO_EXPERIENCE_IDEAS.map((idea) => (
                    <button type="button" key={idea} className="rs-pill" disabled={c.experiences.length >= LIMITS.experiences}
                      onClick={() => set({ experiences: [...c.experiences, { id: newId(), role: idea, company: '', start: '', end: '', description: '' }] })}>+ {idea}</button>
                  ))}
                </div>
                <p className="hint">Clique para criar um item e depois conte o que você fez, o que aprendeu e com quem trabalhou.</p>
              </div>
            )}
            {c.experiences.map((e, i) => (
              <ItemCard key={e.id} title={`${c.noExperience ? 'Vivência' : 'Experiência'} ${i + 1}`} onRemove={() => del('experiences', e.id)}>
                <TextField label={c.noExperience ? 'Atividade ou projeto' : 'Cargo ou função'} value={e.role} onChange={(v) => upd('experiences', e.id, { role: v })} maxLength={120} />
                <TextField label={c.noExperience ? 'Onde ou com quem (opcional)' : 'Empresa ou organização'} value={e.company} onChange={(v) => upd('experiences', e.id, { company: v })} maxLength={120} />
                <div className="rs-two">
                  <TextField label="Início" value={e.start} onChange={(v) => upd('experiences', e.id, { start: v })} maxLength={30} placeholder="03/2024" />
                  <TextField label="Fim" value={e.end} onChange={(v) => upd('experiences', e.id, { end: v })} maxLength={30} placeholder="Atual" />
                </div>
                <TextArea label="O que você fez" value={e.description} onChange={(v) => upd('experiences', e.id, { description: v })} rows={3} placeholder="Descreva suas tarefas e o que aprendeu." />
              </ItemCard>
            ))}
            <button type="button" className="btn secondary rs-add" disabled={c.experiences.length >= LIMITS.experiences}
              onClick={() => set({ experiences: [...c.experiences, { id: newId(), role: '', company: '', start: '', end: '', description: '' }] })}>+ Adicionar experiência</button>
          </Section>

          <Section title="Habilidades">
            <TagInput label="Suas habilidades" items={c.skills} onChange={(v) => set({ skills: v })} max={LIMITS.skills} placeholder="Digite e tecle Enter" suggestions={SKILL_SUGGESTIONS} />
          </Section>

          <Section title="Idiomas">
            {c.languages.map((l, i) => (
              <ItemCard key={l.id} title={`Idioma ${i + 1}`} onRemove={() => del('languages', l.id)}>
                <div className="rs-two">
                  <TextField label="Idioma" value={l.name} onChange={(v) => upd('languages', l.id, { name: v })} maxLength={60} placeholder="Inglês" />
                  <div className="rs-field">
                    <label htmlFor={`${uid}-lv${l.id}`}>Nível</label>
                    <select id={`${uid}-lv${l.id}`} value={l.level} onChange={(e) => upd('languages', l.id, { level: e.target.value })}>
                      <option value="">Selecione</option>
                      {LANG_LEVELS.map((n) => <option key={n} value={n}>{n}</option>)}
                    </select>
                  </div>
                </div>
              </ItemCard>
            ))}
            <button type="button" className="btn secondary rs-add" disabled={c.languages.length >= LIMITS.languages}
              onClick={() => set({ languages: [...c.languages, { id: newId(), name: '', level: '' }] })}>+ Adicionar idioma</button>
          </Section>

          <Section title="Cursos e certificados" intro="Cursos online, oficinas, palestras e certificados.">
            {c.courses.map((x, i) => (
              <ItemCard key={x.id} title={`Curso ${i + 1}`} onRemove={() => del('courses', x.id)}>
                <TextField label="Nome do curso" value={x.name} onChange={(v) => upd('courses', x.id, { name: v })} />
                <TextField label="Instituição" value={x.institution} onChange={(v) => upd('courses', x.id, { institution: v })} />
                <div className="rs-two">
                  <TextField label="Ano" value={x.year} onChange={(v) => upd('courses', x.id, { year: v })} maxLength={30} placeholder="2025" />
                  <TextField label="Carga horária" value={x.hours} onChange={(v) => upd('courses', x.id, { hours: v })} maxLength={30} placeholder="40 horas" />
                </div>
              </ItemCard>
            ))}
            <button type="button" className="btn secondary rs-add" disabled={c.courses.length >= LIMITS.courses}
              onClick={() => set({ courses: [...c.courses, { id: newId(), name: '', institution: '', year: '', hours: '' }] })}>+ Adicionar curso</button>
          </Section>

          <p className={`hint${bytes > MAX_CONTENT_BYTES ? ' error' : ''}`}>Tamanho do currículo: {(bytes / 1024).toFixed(1)} KB de 64 KB.</p>
          <div className="actions left">
            <button type="button" className="btn" onClick={save} disabled={saving || (!dirty && id != null)}>{saving ? 'Salvando…' : 'Salvar'}</button>
            <button type="button" className="btn secondary" onClick={() => window.print()}>Baixar PDF</button>
          </div>
          <p className="hint">Para baixar o PDF, na janela de impressão escolha "Salvar como PDF".</p>
        </div>

        <div className="rs-preview" id={`${uid}-p2`} role="tabpanel" aria-labelledby={`${uid}-t2`}>
          <div className="rs-preview-sticky">{preview}</div>
        </div>
      </div>

      {createPortal(<div className="rs-print-root" aria-hidden="true">{preview}</div>, document.body)}
    </div>
  )
}
