import { Link } from '../lib/router'

export default function NotFound() {
  return (
    <section className="card" aria-labelledby="nf-titulo">
      <h1 id="nf-titulo" className="greet">Não encontramos essa página</h1>
      <p>O endereço pode ter mudado ou não existir. Sem problema: você pode voltar ao início e seguir de lá.</p>
      <div className="actions left">
        <Link to="/" className="btn linkbtn">Ir para o início</Link>
        <Link to="/jornada" className="btn secondary linkbtn">Ver minha jornada</Link>
      </div>
    </section>
  )
}
