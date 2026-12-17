import { useEffect, useRef, useState } from 'react'
import { accountError, deleteAccount, downloadMyData } from '../../lib/account'

const WORD = 'EXCLUIR'

export default function DataPrivacy({ onDeleted }: { onDeleted: () => void }) {
  const [exporting, setExporting] = useState(false)
  const [exportMsg, setExportMsg] = useState<{ ok: boolean; text: string } | null>(null)
  const [deleting, setDeleting] = useState(false)
  const [delError, setDelError] = useState<string | null>(null)
  const [typed, setTyped] = useState('')
  const dlg = useRef<HTMLDialogElement>(null)
  const input = useRef<HTMLInputElement>(null)
  const deletingRef = useRef(false)
  deletingRef.current = deleting

  const canDelete = typed.trim().toLocaleUpperCase('pt-BR') === WORD && !deleting

  // Esc não fecha a janela enquanto a exclusão está em andamento.
  useEffect(() => {
    const d = dlg.current
    if (!d) return
    const onCancel = (e: Event) => {
      if (deletingRef.current) e.preventDefault()
    }
    d.addEventListener('cancel', onCancel)
    return () => d.removeEventListener('cancel', onCancel)
  }, [])

  async function onExport() {
    setExporting(true)
    setExportMsg(null)
    try {
      await downloadMyData()
      setExportMsg({ ok: true, text: 'Pronto! O arquivo upply-meus-dados.json foi baixado.' })
    } catch (e) {
      setExportMsg({ ok: false, text: accountError(e, 'export') })
    } finally {
      setExporting(false)
    }
  }

  function openDialog() {
    setTyped('')
    setDelError(null)
    dlg.current?.showModal()
    input.current?.focus()
  }
  function closeDialog() {
    if (!deleting) dlg.current?.close()
  }

  async function onDelete() {
    if (!canDelete) return
    setDeleting(true)
    setDelError(null)
    try {
      await deleteAccount()
    } catch (e) {
      setDelError(accountError(e, 'delete'))
      setDeleting(false)
      return
    }
    dlg.current?.close()
    onDeleted()
  }

  return (
    <section className="card acct" aria-labelledby="acct-title">
      <h2 id="acct-title">Seus dados e privacidade</h2>
      <p>Seus dados são seus. Aqui você vê o que a Upply guarda, pode baixar uma cópia e pode apagar tudo. <a href="/privacidade">Ler a política de privacidade</a>.</p>
      <div className="acct-cols">
        <div>
          <h3>O que guardamos</h3>
          <ul>
            <li>E-mail e nome da sua conta Google</li>
            <li>Suas respostas do questionário</li>
            <li>Seus currículos</li>
            <li>As vagas que você salvou</li>
            <li>Seu progresso nas lições e listas</li>
          </ul>
        </div>
        <div>
          <h3>O que não guardamos</h3>
          <ul>
            <li>Sua senha do Google</li>
            <li>Gravações da sua voz</li>
            <li>Sua data de nascimento</li>
          </ul>
        </div>
      </div>

      <div className="acct-block">
        <h3>Baixar meus dados</h3>
        <p className="muted">Você recebe um arquivo com tudo o que guardamos sobre você.</p>
        <div className="actions left">
          <button type="button" className="btn secondary" onClick={onExport} disabled={exporting}>
            {exporting ? 'Preparando…' : 'Baixar meus dados'}
          </button>
        </div>
        <div aria-live="polite">
          {exportMsg && (
            <p className={exportMsg.ok ? 'acct-ok' : 'error'} role={exportMsg.ok ? undefined : 'alert'}>{exportMsg.text}</p>
          )}
        </div>
      </div>

      <div className="acct-danger">
        <h3>Excluir minha conta</h3>
        <p>Apaga sua conta e todos os seus dados da Upply. Essa ação é permanente e não pode ser desfeita.</p>
        <div className="actions left">
          <button type="button" className="btn acct-del" onClick={openDialog}>Excluir minha conta</button>
        </div>
      </div>

      <dialog ref={dlg} className="acct-dialog" aria-labelledby="acct-dlg-title" aria-describedby="acct-dlg-desc">
        <h2 id="acct-dlg-title">Excluir sua conta?</h2>
        <div id="acct-dlg-desc">
          <p>
            Vamos apagar sua conta e tudo o que está nela: respostas, currículos, vagas salvas e progresso.{' '}
            <strong>Isso é permanente e irreversível.</strong> Não conseguimos recuperar depois.
          </p>
          <p>Antes de continuar, que tal baixar seus dados? Feche esta janela e use o botão "Baixar meus dados".</p>
        </div>
        <label htmlFor="acct-confirm" className="acct-label">Para confirmar, digite {WORD}</label>
        <input
          id="acct-confirm"
          ref={input}
          type="text"
          value={typed}
          onChange={(e) => setTyped(e.target.value)}
          autoComplete="off"
          autoCapitalize="characters"
          spellCheck={false}
          disabled={deleting}
          onKeyDown={(e) => {
            if (e.key === 'Enter') {
              e.preventDefault()
              void onDelete()
            }
          }}
        />
        <div aria-live="polite">
          {deleting && <p className="muted">Excluindo seus dados…</p>}
          {delError && <p className="error" role="alert">{delError}</p>}
        </div>
        <div className="actions left">
          <button type="button" className="btn secondary" onClick={closeDialog} disabled={deleting}>Cancelar</button>
          <button type="button" className="btn acct-del" onClick={onDelete} disabled={!canDelete}>
            {deleting ? 'Excluindo…' : 'Excluir tudo definitivamente'}
          </button>
        </div>
      </dialog>
    </section>
  )
}
