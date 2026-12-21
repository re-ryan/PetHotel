import { useEffect, useRef, useState } from 'react'
import heroPetHotel from '../assets/hero-pethotel.png'
import {
  AutenticacaoServiceError,
  autenticar,
  redefinirSenha,
  solicitarRecuperacaoSenha,
} from '../services/autenticacaoService.js'
import Icon from './Icon.jsx'

const FORMULARIO_LOGIN = { email: '', senha: '' }
const FORMULARIO_REDEFINICAO = { novaSenha: '', confirmacaoSenha: '' }

export default function LoginDialog({
  onFechar,
  onAbrirCadastro,
  onAutenticado,
  onRecuperacaoConcluida,
  retornarFocoRef,
  tokenRecuperacao = '',
}) {
  const [modo, setModo] = useState(tokenRecuperacao ? 'redefinir' : 'login')
  const [mensagem, setMensagem] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [login, setLogin] = useState(FORMULARIO_LOGIN)
  const [emailRecuperacao, setEmailRecuperacao] = useState('')
  const [redefinicao, setRedefinicao] = useState(FORMULARIO_REDEFINICAO)
  const campoPrincipalRef = useRef(null)

  useEffect(() => {
    const overflowAnterior = document.body.style.overflow
    const elementoRetornoFoco = retornarFocoRef.current
    const fecharComEscape = (evento) => evento.key === 'Escape' && onFechar()
    document.body.style.overflow = 'hidden'
    document.addEventListener('keydown', fecharComEscape)
    return () => {
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
      elementoRetornoFoco?.focus()
    }
  }, [onFechar, retornarFocoRef])

  useEffect(() => {
    const foco = window.requestAnimationFrame(() => campoPrincipalRef.current?.focus())
    return () => window.cancelAnimationFrame(foco)
  }, [modo])

  const voltarAoLogin = () => {
    setModo('login')
    setMensagem(null)
  }

  const enviarLogin = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setMensagem(null)
    try {
      const usuario = await autenticar(login)
      setLogin(FORMULARIO_LOGIN)
      onAutenticado(usuario)
    } catch (erro) {
      setMensagem({
        tipo: 'error',
        texto: erro instanceof AutenticacaoServiceError
          ? erro.message
          : 'Não foi possível entrar na plataforma.',
      })
    } finally {
      setEnviando(false)
    }
  }

  const enviarSolicitacao = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setMensagem(null)
    try {
      await solicitarRecuperacaoSenha(emailRecuperacao)
      setMensagem({
        tipo: 'success',
        texto: 'Se o e-mail estiver cadastrado, enviaremos um link válido por 30 minutos.',
      })
    } catch (erro) {
      setMensagem({
        tipo: 'error',
        texto: erro instanceof AutenticacaoServiceError
          ? erro.message
          : 'Não foi possível solicitar a recuperação de senha.',
      })
    } finally {
      setEnviando(false)
    }
  }

  const enviarRedefinicao = async (evento) => {
    evento.preventDefault()
    setMensagem(null)
    if (redefinicao.novaSenha !== redefinicao.confirmacaoSenha) {
      setMensagem({ tipo: 'error', texto: 'As senhas informadas não coincidem.' })
      return
    }

    setEnviando(true)
    try {
      await redefinirSenha({ token: tokenRecuperacao, novaSenha: redefinicao.novaSenha })
      setRedefinicao(FORMULARIO_REDEFINICAO)
      setModo('login')
      setMensagem({ tipo: 'success', texto: 'Senha redefinida. Entre novamente com a nova senha.' })
      onRecuperacaoConcluida()
    } catch (erro) {
      setMensagem({
        tipo: 'error',
        texto: erro instanceof AutenticacaoServiceError
          ? erro.message
          : 'Não foi possível redefinir a senha.',
      })
    } finally {
      setEnviando(false)
    }
  }

  const titulo = {
    login: 'Entre na sua conta',
    solicitar: 'Recupere sua senha',
    redefinir: 'Crie uma nova senha',
  }[modo]

  return (
    <div className="login-overlay" onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}>
      <section className="login-dialog" role="dialog" aria-modal="true" aria-labelledby="login-title">
        <div className="login-visual">
          <img src={heroPetHotel} alt="" />
          <div className="login-visual-shade" />
          <div className="login-visual-content">
            <span className="login-brand-mark"><Icon name="paw" size={24} /></span>
            <div><span className="eyebrow">PetHotel</span><h2>O cuidado continua daqui.</h2><p>Acompanhe reservas, anúncios e os detalhes de cada estadia.</p></div>
          </div>
        </div>
        <div className="login-content">
          <button className="login-close" type="button" aria-label="Fechar tela de login" onClick={onFechar}>×</button>
          <div className="login-heading">
            <span className="eyebrow">{modo === 'login' ? 'Bem-vindo de volta' : 'Acesso à conta'}</span>
            <h2 id="login-title">{titulo}</h2>
            <p>{modo === 'login' ? 'O acesso é único para tutores, anfitriões e administração.' : 'Use o e-mail cadastrado na plataforma.'}</p>
          </div>

          {modo === 'login' && (
            <form className="login-form" onSubmit={enviarLogin}>
              <label htmlFor="login-email">E-mail</label>
              <input id="login-email" name="email" type="email" ref={campoPrincipalRef} value={login.email} onChange={(evento) => setLogin((atual) => ({ ...atual, email: evento.target.value }))} autoComplete="email" placeholder="voce@exemplo.com" required />
              <div className="password-label"><label htmlFor="login-password">Senha</label><button className="login-text-button" type="button" onClick={() => { setModo('solicitar'); setMensagem(null) }}>Esqueci minha senha</button></div>
              <input id="login-password" name="password" type="password" value={login.senha} onChange={(evento) => setLogin((atual) => ({ ...atual, senha: evento.target.value }))} autoComplete="current-password" placeholder="Digite sua senha" minLength="8" maxLength="72" required />
              <button className="login-submit" type="submit" disabled={enviando}>{enviando ? 'Entrando...' : 'Entrar na plataforma'}</button>
            </form>
          )}

          {modo === 'solicitar' && (
            <form className="login-form" onSubmit={enviarSolicitacao}>
              <label htmlFor="recovery-email">E-mail</label>
              <input id="recovery-email" name="email" type="email" ref={campoPrincipalRef} value={emailRecuperacao} onChange={(evento) => setEmailRecuperacao(evento.target.value)} autoComplete="email" placeholder="voce@exemplo.com" maxLength="150" required />
              <button className="login-submit" type="submit" disabled={enviando}>{enviando ? 'Enviando...' : 'Enviar link de recuperação'}</button>
              <button className="login-secondary" type="button" onClick={voltarAoLogin}>Voltar ao login</button>
            </form>
          )}

          {modo === 'redefinir' && (
            <form className="login-form" onSubmit={enviarRedefinicao}>
              <label htmlFor="new-password">Nova senha</label>
              <input id="new-password" name="new-password" type="password" ref={campoPrincipalRef} value={redefinicao.novaSenha} onChange={(evento) => setRedefinicao((atual) => ({ ...atual, novaSenha: evento.target.value }))} autoComplete="new-password" minLength="8" maxLength="72" required />
              <label htmlFor="confirm-password">Confirme a nova senha</label>
              <input id="confirm-password" name="confirm-password" type="password" value={redefinicao.confirmacaoSenha} onChange={(evento) => setRedefinicao((atual) => ({ ...atual, confirmacaoSenha: evento.target.value }))} autoComplete="new-password" minLength="8" maxLength="72" required />
              <button className="login-submit" type="submit" disabled={enviando}>{enviando ? 'Salvando...' : 'Redefinir senha'}</button>
            </form>
          )}

          {mensagem && <p className={`login-feedback ${mensagem.tipo}`} role={mensagem.tipo === 'error' ? 'alert' : 'status'}>{mensagem.texto}</p>}
          {modo === 'login' && <p className="login-register">Ainda não tem cadastro? <button type="button" onClick={onAbrirCadastro}>Crie sua conta</button></p>}
        </div>
      </section>
    </div>
  )
}
