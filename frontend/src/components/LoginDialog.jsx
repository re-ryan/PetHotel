import { useEffect, useRef, useState } from 'react'
import heroPetHotel from '../assets/hero-pethotel.png'
import {
  AutenticacaoServiceError,
  autenticar,
} from '../services/autenticacaoService.js'
import Icon from './Icon.jsx'

const FORMULARIO_INICIAL = { email: '', senha: '' }

export default function LoginDialog({ onFechar, onAbrirCadastro, onAutenticado, retornarFocoRef }) {
  const [mensagem, setMensagem] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const campoEmailRef = useRef(null)

  useEffect(() => {
    const overflowAnterior = document.body.style.overflow
    const elementoRetornoFoco = retornarFocoRef.current
    const focarEmail = window.requestAnimationFrame(() => campoEmailRef.current?.focus())
    const fecharComEscape = (evento) => evento.key === 'Escape' && onFechar()
    document.body.style.overflow = 'hidden'
    document.addEventListener('keydown', fecharComEscape)
    return () => {
      window.cancelAnimationFrame(focarEmail)
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
      elementoRetornoFoco?.focus()
    }
  }, [onFechar, retornarFocoRef])

  const enviar = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setMensagem('')

    try {
      const usuario = await autenticar(formulario)
      setFormulario(FORMULARIO_INICIAL)
      onAutenticado(usuario)
    } catch (erro) {
      setMensagem(
        erro instanceof AutenticacaoServiceError
          ? erro.message
          : 'Não foi possível entrar na plataforma.',
      )
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div className="login-overlay" onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}>
      <section className="login-dialog" role="dialog" aria-modal="true" aria-labelledby="login-title">
        <div className="login-visual"><img src={heroPetHotel} alt="" /><div className="login-visual-shade" /><div className="login-visual-content"><span className="login-brand-mark"><Icon name="paw" size={24} /></span><div><span className="eyebrow">PetHotel</span><h2>O cuidado continua daqui.</h2><p>Acompanhe reservas, anúncios e os detalhes de cada estadia.</p></div></div></div>
        <div className="login-content">
          <button className="login-close" type="button" aria-label="Fechar tela de login" onClick={onFechar}>×</button>
          <div className="login-heading"><span className="eyebrow">Bem-vindo de volta</span><h2 id="login-title">Entre na sua conta</h2><p>O acesso é único para tutores, anfitriões e administração.</p></div>
          <form className="login-form" onSubmit={enviar}>
            <label htmlFor="login-email">E-mail</label><input id="login-email" name="email" type="email" ref={campoEmailRef} value={formulario.email} onChange={(evento) => setFormulario((atual) => ({ ...atual, email: evento.target.value }))} autoComplete="email" placeholder="voce@exemplo.com" required />
            <div className="password-label"><label htmlFor="login-password">Senha</label><span>Use sua senha cadastrada</span></div>
            <input id="login-password" name="password" type="password" value={formulario.senha} onChange={(evento) => setFormulario((atual) => ({ ...atual, senha: evento.target.value }))} autoComplete="current-password" placeholder="Digite sua senha" minLength="8" required />
            <button className="login-submit" type="submit" disabled={enviando}>{enviando ? 'Entrando...' : 'Entrar na plataforma'}</button>{mensagem && <p className="login-feedback error" role="alert">{mensagem}</p>}
          </form>
          <p className="login-register">Ainda não tem cadastro? <button type="button" onClick={onAbrirCadastro}>Crie sua conta</button></p>
        </div>
      </section>
    </div>
  )
}
