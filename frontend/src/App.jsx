import { useEffect, useRef, useState } from 'react'
import acomodacaoGatos from './assets/acomodacao-gatos.png'
import cuidadoPetHotel from './assets/cuidado-pethotel.png'
import heroPetHotel from './assets/hero-pethotel.png'
import CadastroUsuarioDialog from './components/CadastroUsuarioDialog.jsx'
import {
  AutenticacaoServiceError,
  autenticar,
  consultarSessao,
} from './services/autenticacaoService.js'
import { StatusServiceError, consultarStatus } from './services/statusService.js'
import './App.css'

const servicos = [
  {
    tipo: 'HOTEL',
    rotulo: 'Hotel',
    titulo: 'Hospedagem com conforto e segurança',
    descricao: 'Espaços preparados para receber o pet durante todo o período da reserva.',
    imagem: heroPetHotel,
    imagemAlt: 'Cão e gato descansando juntos em um ambiente acolhedor',
    detalhes: ['Pernoite', 'Diária por animal'],
  },
  {
    tipo: 'CRECHE',
    rotulo: 'Creche',
    titulo: 'Cuidado e companhia durante o dia',
    descricao: 'Uma opção para tutores que procuram rotina, atenção e um ambiente protegido.',
    imagem: acomodacaoGatos,
    imagemAlt: 'Gato descansando em uma acomodação clara e confortável',
    detalhes: ['Período diurno', 'Capacidade controlada'],
  },
  {
    tipo: 'PET_SITTING',
    rotulo: 'Pet sitter',
    titulo: 'Atenção individual para cada pet',
    descricao: 'Cuidado oferecido por anfitriões contratados e cadastrados pela administração.',
    imagem: cuidadoPetHotel,
    imagemAlt: 'Pet sitter oferecendo atenção a um cão em uma área externa segura',
    detalhes: ['Cuidado individual', 'Anfitrião contratado'],
  },
]

const etapas = [
  ['01', 'Encontre', 'Consulte hotéis, creches e pet sitters em um só lugar.'],
  ['02', 'Escolha', 'Compare o serviço, as espécies aceitas e a disponibilidade.'],
  ['03', 'Solicite', 'Selecione seus animais e envie a solicitação de reserva.'],
  ['04', 'Acompanhe', 'Tutor e anfitrião acompanham a situação até a finalização.'],
]

const ROTULOS_PERFIL = {
  ADMIN: 'Administração',
  TUTOR: 'Tutor',
  ANFITRIAO: 'Anfitrião',
}

function Icon({ name, size = 20 }) {
  const paths = {
    paw: <><circle cx="7" cy="7" r="2" /><circle cx="12" cy="5" r="2" /><circle cx="17" cy="7" r="2" /><circle cx="19" cy="12" r="2" /><path d="M7.8 13.2c1.2-2.1 2.5-3.2 4.2-3.2s3 1.1 4.2 3.2c1.4 2.5-.2 5.8-3.1 5.8h-2.2c-2.9 0-4.5-3.3-3.1-5.8Z" /></>,
    shield: <><path d="M12 3 5 6v5c0 4.6 2.8 8 7 10 4.2-2 7-5.4 7-10V6l-7-3Z" /><path d="m9 12 2 2 4-4" /></>,
    arrow: <><path d="M5 12h14" /><path d="m14 7 5 5-5 5" /></>,
  }

  return (
    <svg aria-hidden="true" className="icon" width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
      {paths[name]}
    </svg>
  )
}

async function obterEstadoConexao(signal) {
  try {
    const dados = await consultarStatus({ signal })
    return { estado: 'online', dados }
  } catch (erro) {
    if (erro?.name === 'AbortError') return null
    const mensagem = erro instanceof StatusServiceError ? erro.message : 'Não foi possível verificar a conexão.'
    return { estado: 'offline', mensagem }
  }
}

function App() {
  const [conexao, setConexao] = useState({ estado: 'carregando' })
  const [loginAberto, setLoginAberto] = useState(false)
  const [cadastroAberto, setCadastroAberto] = useState(false)
  const [mensagemLogin, setMensagemLogin] = useState('')
  const [enviandoLogin, setEnviandoLogin] = useState(false)
  const [formularioLogin, setFormularioLogin] = useState({ email: '', senha: '' })
  const [sessao, setSessao] = useState({ estado: 'carregando', usuario: null })
  const botaoLoginRef = useRef(null)
  const campoEmailRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    obterEstadoConexao(controller.signal).then((estado) => estado && setConexao(estado))
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    consultarSessao({ signal: controller.signal })
      .then((usuario) => setSessao({
        estado: usuario ? 'autenticada' : 'anonima',
        usuario,
      }))
      .catch((erro) => {
        if (erro?.name !== 'AbortError') {
          setSessao({ estado: 'anonima', usuario: null })
        }
      })
    return () => controller.abort()
  }, [])

  useEffect(() => {
    if (!loginAberto) return undefined
    const overflowAnterior = document.body.style.overflow
    const botaoLogin = botaoLoginRef.current
    const focarEmail = window.requestAnimationFrame(() => campoEmailRef.current?.focus())
    const fecharComEscape = (evento) => evento.key === 'Escape' && setLoginAberto(false)
    document.body.style.overflow = 'hidden'
    document.addEventListener('keydown', fecharComEscape)
    return () => {
      window.cancelAnimationFrame(focarEmail)
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
      botaoLogin?.focus()
    }
  }, [loginAberto])

  const tentarNovamente = async () => {
    setConexao({ estado: 'carregando' })
    const estado = await obterEstadoConexao()
    if (estado) setConexao(estado)
  }

  const abrirCadastro = () => {
    setLoginAberto(false)
    setCadastroAberto(true)
  }

  const abrirLogin = () => {
    setMensagemLogin('')
    setLoginAberto(true)
  }

  const enviarLogin = async (evento) => {
    evento.preventDefault()
    setEnviandoLogin(true)
    setMensagemLogin('')

    try {
      const usuario = await autenticar(formularioLogin)
      setSessao({ estado: 'autenticada', usuario })
      setFormularioLogin({ email: '', senha: '' })
      setLoginAberto(false)
    } catch (erro) {
      setMensagemLogin(
        erro instanceof AutenticacaoServiceError
          ? erro.message
          : 'Não foi possível entrar na plataforma.',
      )
    } finally {
      setEnviandoLogin(false)
    }
  }

  const rotuloConexao = {
    carregando: 'Verificando conexão com a plataforma',
    online: conexao.dados?.mensagem ?? 'Plataforma conectada',
    offline: conexao.mensagem ?? 'Backend indisponível',
  }[conexao.estado]

  return (
    <div className="site-shell">
      <header className="site-header">
        <div className="header-top">
          <a className="brand" href="#inicio" aria-label="PetHotel — início">
            <span className="brand-mark"><Icon name="paw" size={23} /></span>
            <strong>Pet<span>Hotel</span></strong>
          </a>
          <nav className="main-nav" aria-label="Navegação principal">
            <a className="active" href="#inicio">Início</a>
            <a href="#modalidades">Modalidades</a>
            <a href="#como-funciona">Como funciona</a>
            <a href="#parceria">Seja um anfitrião</a>
          </nav>
          <div className="header-actions">
            {sessao.estado === 'autenticada' ? (
              <button
                className="session-trigger"
                type="button"
                onClick={() => sessao.usuario.perfil === 'TUTOR' && setCadastroAberto(true)}
                disabled={sessao.usuario.perfil !== 'TUTOR'}
                title={sessao.usuario.perfil === 'TUTOR' ? 'Gerenciar meus dados' : 'Sessão autenticada'}
              >
                <span>{ROTULOS_PERFIL[sessao.usuario.perfil]}</span>
                <strong>{sessao.usuario.nome}</strong>
              </button>
            ) : (
              <>
                <button className="login-trigger" type="button" ref={botaoLoginRef} onClick={abrirLogin}>Entrar</button>
                <button className="create-account" type="button" onClick={abrirCadastro}>Criar conta</button>
              </>
            )}
          </div>
        </div>

      </header>

      <main id="inicio">
        <section className="modalities-section" id="modalidades" aria-labelledby="modalities-title">
          <div className="modalities-heading">
            <h1 id="modalities-title">Aqui seu pet se sente em casa</h1>
            <p>Conheça as modalidades oferecidas pelos anfitriões parceiros do PetHotel.</p>
          </div>

          <div className="service-grid">
            {servicos.map((servico) => (
              <article className="service-card" key={servico.tipo}>
                <div className="card-media">
                  <img src={servico.imagem} alt={servico.imagemAlt} />
                  <span className="card-badge"><Icon name="shield" size={14} /> Modalidade</span>
                  <span className="card-service">{servico.rotulo}</span>
                </div>
                <div className="card-content">
                  <h2>{servico.titulo}</h2>
                  <p>{servico.descricao}</p>
                  <ul>{servico.detalhes.map((detalhe) => <li key={detalhe}>{detalhe}</li>)}</ul>
                  <a href="#como-funciona">Como funciona <Icon name="arrow" size={15} /></a>
                </div>
              </article>
            ))}
          </div>
        </section>

        <section className="steps-section" id="como-funciona" aria-labelledby="steps-title">
          <div className="section-intro"><span className="eyebrow">Como funciona</span><h2 id="steps-title">Da descoberta ao acompanhamento da reserva.</h2><p>Um fluxo claro para tutores e anfitriões.</p></div>
          <ol className="steps-grid">{etapas.map(([numero, titulo, descricao]) => <li key={numero}><span>{numero}</span><h3>{titulo}</h3><p>{descricao}</p></li>)}</ol>
        </section>

        <section className="partner-section" id="parceria" aria-labelledby="partner-title">
          <div><span className="eyebrow">Para anfitriões</span><h2 id="partner-title">Uma parceria construída antes do primeiro anúncio.</h2><p>A equipe conhece o serviço, formaliza o contrato e a administração cria o acesso do anfitrião à plataforma.</p></div>
          <ol><li><span>01</span><strong>Conversa inicial</strong></li><li><span>02</span><strong>Análise e contrato</strong></li><li><span>03</span><strong>Cadastro pela administração</strong></li></ol>
        </section>
      </main>

      <footer className="site-footer">
        <a className="brand" href="#inicio" aria-label="PetHotel — voltar ao início"><span className="brand-mark"><Icon name="paw" size={20} /></span><strong>Pet<span>Hotel</span></strong></a>
        <div className="footer-meta">
          <p>Projeto acadêmico de Desenvolvimento Full Stack com React e Spring Boot.</p>
          <p className={`connection-line footer-connection ${conexao.estado}`} role="status">
            <Icon name="shield" size={15} />
            <span>{rotuloConexao}</span>
            {conexao.estado === 'offline' && <button type="button" onClick={tentarNovamente}>Tentar novamente</button>}
          </p>
        </div>
        <a href="#inicio">Voltar ao início ↑</a>
      </footer>

      {loginAberto && (
        <div className="login-overlay" onMouseDown={(evento) => evento.target === evento.currentTarget && setLoginAberto(false)}>
          <section className="login-dialog" role="dialog" aria-modal="true" aria-labelledby="login-title">
            <div className="login-visual"><img src={heroPetHotel} alt="" /><div className="login-visual-shade" /><div className="login-visual-content"><span className="login-brand-mark"><Icon name="paw" size={24} /></span><div><span className="eyebrow">PetHotel</span><h2>O cuidado continua daqui.</h2><p>Acompanhe reservas, anúncios e os detalhes de cada estadia.</p></div></div></div>
            <div className="login-content">
              <button className="login-close" type="button" aria-label="Fechar tela de login" onClick={() => setLoginAberto(false)}>×</button>
              <div className="login-heading"><span className="eyebrow">Bem-vindo de volta</span><h2 id="login-title">Entre na sua conta</h2><p>O acesso é único para tutores, anfitriões e administração.</p></div>
              <form className="login-form" onSubmit={enviarLogin}>
                <label htmlFor="login-email">E-mail</label><input id="login-email" name="email" type="email" ref={campoEmailRef} value={formularioLogin.email} onChange={(evento) => setFormularioLogin((atual) => ({ ...atual, email: evento.target.value }))} autoComplete="email" placeholder="voce@exemplo.com" required />
                <div className="password-label"><label htmlFor="login-password">Senha</label><span>Use sua senha cadastrada</span></div>
                <input id="login-password" name="password" type="password" value={formularioLogin.senha} onChange={(evento) => setFormularioLogin((atual) => ({ ...atual, senha: evento.target.value }))} autoComplete="current-password" placeholder="Digite sua senha" minLength="8" required />
                <button className="login-submit" type="submit" disabled={enviandoLogin}>{enviandoLogin ? 'Entrando...' : 'Entrar na plataforma'}</button>{mensagemLogin && <p className="login-feedback error" role="alert">{mensagemLogin}</p>}
              </form>
              <p className="login-register">Ainda não tem cadastro? <button type="button" onClick={abrirCadastro}>Crie sua conta</button></p>
            </div>
          </section>
        </div>
      )}
      {cadastroAberto && (
        <CadastroUsuarioDialog
          tutorInicial={sessao.usuario?.perfil === 'TUTOR' ? sessao.usuario : null}
          onFechar={() => setCadastroAberto(false)}
          onAutenticado={(usuario) => setSessao({ estado: 'autenticada', usuario })}
          onTutorAtualizado={(tutor) => setSessao((atual) => ({
            ...atual,
            usuario: { ...atual.usuario, nome: tutor.nome, email: tutor.email },
          }))}
          onContaInativada={() => {
            setSessao({ estado: 'anonima', usuario: null })
          }}
        />
      )}
    </div>
  )
}

export default App
