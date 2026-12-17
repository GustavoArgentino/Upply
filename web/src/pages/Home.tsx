import type { User } from '../api'
import { IconProfile, TitleIcon } from '../components/art/Icons'
import DataPrivacy from '../components/account/DataPrivacy'
import type { Answers } from '../lib/profile'

interface Props {
  user: User
  answers: Answers
  busy: boolean
  onRetake: () => void
  onLogout: () => void
  onDeleted: () => void
}

function Row({ label, value }: { label: string; value: string | string[] }) {
  const text = Array.isArray(value) ? value.join(', ') : value
  if (!text) return null
  return (
    <div className="sum-row">
      <dt>{label}</dt>
      <dd>{text}</dd>
    </div>
  )
}

export default function Home({ user, answers: a, busy, onRetake, onLogout, onDeleted }: Props) {
  const name = a.name.trim() || user.name
  const withOther = (list: string[], other: string) => (other.trim() ? [...list, other.trim()] : list)
  return (
    <>
    <section className="card" aria-labelledby="home-title">
      <h2 id="home-title" className="greet"><TitleIcon><IconProfile /></TitleIcon>Olá, {name}</h2>
      <p className="muted">{user.email}</p>
      <p>Que bom ter você aqui! Este é o resumo do seu perfil. Você pode refazer o questionário quando quiser.</p>
      <h3>Seu perfil</h3>
      <dl className="summary">
        <Row label="Faixa etária" value={a.ageRange} />
        <Row label="Escolaridade" value={a.education} />
        <Row label="Curso ou área" value={a.course} />
        <Row label="Interesses" value={[...a.interests, ...a.customInterests]} />
        <Row label="Experiência" value={withOther(a.experience ? [a.experience] : [], a.experienceOther)} />
        <Row label="Buscando" value={withOther(a.seeking, a.seekingOther)} />
        <Row label="Currículo" value={a.hasResume} />
        <Row label="Dificuldades" value={withOther(a.difficulties, a.difficultiesOther)} />
        <Row label="Habilidades a desenvolver" value={withOther(a.skills, a.skillsOther)} />
        <Row label="Quer aprender agora" value={withOther(a.learnNow, a.learnNowOther)} />
        <Row label="Objetivo" value={a.goal} />
      </dl>
      <div className="actions left">
        <button type="button" className="btn" onClick={onRetake} disabled={busy}>Refazer questionário</button>
        <button type="button" className="btn secondary" onClick={onLogout} disabled={busy}>Sair</button>
      </div>
    </section>
    <DataPrivacy onDeleted={onDeleted} />
    </>
  )
}
