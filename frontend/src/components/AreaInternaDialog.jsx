import { useEffect, useRef } from 'react'
import { obterAreaInterna, ROTULOS_PERFIL } from '../areaInterna.js'
import Icon from './Icon.jsx'

function AreaInternaDialog({ usuario, onFechar, onAbrirAcao, retornarFocoRef }) {
  const botaoFecharRef = useRef(null)
  const area = obterAreaInterna(usuario?.perfil)

  useEffect(() => {
    const overflowAnterior = document.body.style.overflow
    const elementoRetornoFoco = retornarFocoRef?.current
    const focarFechar = window.requestAnimationFrame(() => botaoFecharRef.current?.focus())
    const fecharComEscape = (evento) => evento.key === 'Escape' && onFechar()

    document.body.style.overflow = 'hidden'
    document.addEventListener('keydown', fecharComEscape)

    return () => {
      window.cancelAnimationFrame(focarFechar)
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
      elementoRetornoFoco?.focus()
    }
  }, [onFechar, retornarFocoRef])

  if (!area) return null

  return (
    <div
      className="workspace-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="workspace-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="workspace-title"
      >
        <header className="workspace-heading">
          <div>
            <span className="eyebrow">{area.contexto}</span>
            <h2 id="workspace-title">Olá, {usuario.nome}.</h2>
            <p>{area.titulo}</p>
          </div>
          <div className="workspace-heading-actions">
            <span>{ROTULOS_PERFIL[usuario.perfil]}</span>
            <button
              ref={botaoFecharRef}
              type="button"
              aria-label="Fechar minha área"
              onClick={onFechar}
            >
              ×
            </button>
          </div>
        </header>

        <div className="workspace-content">
          <div className="workspace-intro">
            <span className="workspace-mark"><Icon name="paw" size={24} /></span>
            <div>
              <h3>{area.titulo}</h3>
              <p>{area.descricao}</p>
            </div>
          </div>

          <div className={`workspace-grid profile-${usuario.perfil.toLowerCase()}`}>
            {area.acoes.map((acao) => (
              <button
                className="workspace-card"
                type="button"
                key={acao.id}
                onClick={() => onAbrirAcao(acao.id)}
              >
                <span className="workspace-card-number">{acao.numero}</span>
                <span className="workspace-card-copy">
                  <strong>{acao.titulo}</strong>
                  <small>{acao.descricao}</small>
                </span>
                <span className="workspace-card-arrow"><Icon name="arrow" size={18} /></span>
              </button>
            ))}
          </div>

          <p className="workspace-security-note">
            <Icon name="shield" size={16} />
            Seu perfil define as informações e operações disponíveis nesta área.
          </p>
        </div>
      </section>
    </div>
  )
}

export default AreaInternaDialog
