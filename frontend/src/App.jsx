import { useEffect, useRef, useState } from 'react'
import acomodacaoGatos from './assets/acomodacao-gatos.png'
import cuidadoPetHotel from './assets/cuidado-pethotel.png'
import heroPetHotel from './assets/hero-pethotel.png'
import CadastroUsuarioDialog from './components/CadastroUsuarioDialog.jsx'
import { EspecieServiceError, listarEspecies } from './services/especieService.js'
import { StatusServiceError, consultarStatus } from './services/statusService.js'
import './App.css'

const beneficios = [
  {
    simbolo: '⌂',
    titulo: 'Para quem procura',
    descricao: 'Tutores encontram hotéis, hospedagens domiciliares e pet sitters em um só lugar.',
  },
  {
    simbolo: '♡',
    titulo: 'Para quem oferece',
    descricao: 'Prestadores divulgam seus espaços, serviços, disponibilidade e valor da diária.',
  },
  {
    simbolo: '◎',
    titulo: 'Reserva organizada',
    descricao: 'Período, animais selecionados e situação da reserva ficam claros para as duas partes.',
  },
]

const etapas = [
  {
    numero: '01',
    titulo: 'Prestadores divulgam',
    descricao: 'Hotéis, creches e pet sitters publicam seus espaços e serviços.',
  },
  {
    numero: '02',
    titulo: 'Tutores encontram',
    descricao: 'O tutor consulta opções compatíveis com seu animal e sua necessidade.',
  },
  {
    numero: '03',
    titulo: 'A reserva é solicitada',
    descricao: 'O prestador recebe a solicitação e confirma a disponibilidade do período.',
  },
  {
    numero: '04',
    titulo: 'A reserva é acompanhada',
    descricao: 'Tutor e prestador acompanham a situação da solicitação até sua finalização.',
  },
]

async function obterEstadoConexao(signal) {
  try {
    const dados = await consultarStatus({ signal })
    return { estado: 'online', dados }
  } catch (erro) {
    if (erro?.name === 'AbortError') {
      return null
    }

    const mensagem = erro instanceof StatusServiceError
      ? erro.message
      : 'Não foi possível verificar a conexão.'

    return { estado: 'offline', mensagem }
  }
}

async function obterEstadoEspecies(signal) {
  try {
    const dados = await listarEspecies({ signal })
    return { estado: 'pronto', dados }
  } catch (erro) {
    if (erro?.name === 'AbortError') {
      return null
    }

    const mensagem = erro instanceof EspecieServiceError
      ? erro.message
      : 'Não foi possível consultar as espécies.'

    return { estado: 'erro', mensagem }
  }
}

function App() {
  const [conexao, setConexao] = useState({ estado: 'carregando' })
  const [especies, setEspecies] = useState({ estado: 'carregando', dados: [] })
  const [loginAberto, setLoginAberto] = useState(false)
  const [cadastroAberto, setCadastroAberto] = useState(false)
  const [mensagemLogin, setMensagemLogin] = useState('')
  const botaoLoginRef = useRef(null)
  const campoEmailRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    obterEstadoConexao(controller.signal).then((proximoEstado) => {
      if (proximoEstado) {
        setConexao(proximoEstado)
      }
    })
    obterEstadoEspecies(controller.signal).then((proximoEstado) => {
      if (proximoEstado) {
        setEspecies(proximoEstado)
      }
    })

    return () => controller.abort()
  }, [])

  const tentarNovamente = async () => {
    setConexao({ estado: 'carregando' })
    const proximoEstado = await obterEstadoConexao()

    if (proximoEstado) {
      setConexao(proximoEstado)
    }
  }

  const tentarEspeciesNovamente = async () => {
    setEspecies({ estado: 'carregando', dados: [] })
    const proximoEstado = await obterEstadoEspecies()

    if (proximoEstado) {
      setEspecies(proximoEstado)
    }
  }

  const abrirCadastro = () => {
    setLoginAberto(false)
    setCadastroAberto(true)
  }

  useEffect(() => {
    if (!loginAberto) {
      return undefined
    }

    const overflowAnterior = document.body.style.overflow
    const botaoLogin = botaoLoginRef.current
    const focarEmail = window.requestAnimationFrame(() => campoEmailRef.current?.focus())
    const fecharComEscape = (evento) => {
      if (evento.key === 'Escape') {
        setLoginAberto(false)
      }
    }

    document.body.style.overflow = 'hidden'
    document.addEventListener('keydown', fecharComEscape)

    return () => {
      window.cancelAnimationFrame(focarEmail)
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
      botaoLogin?.focus()
    }
  }, [loginAberto])

  const rotuloConexao = {
    carregando: 'Verificando conexão',
    online: conexao.dados?.mensagem ?? 'Sistema online',
    offline: conexao.mensagem ?? 'Backend indisponível',
  }[conexao.estado]

  return (
    <div className="site-shell">
      <header className="site-header">
        <a className="brand" href="#inicio" aria-label="PetHotel — início">
          <span className="brand-mark" aria-hidden="true">P</span>
          <span>
            <strong>PetHotel</strong>
            <small>Hospedagem & cuidado</small>
          </span>
        </a>

        <nav className="main-nav" aria-label="Navegação principal">
          <a className="active" href="#inicio">Home</a>
          <a href="#espacos">Espaços e serviços</a>
          <a href="#cuidados">Cuidados</a>
          <a href="#como-funciona">Como funciona</a>
        </nav>

        <div className="header-actions">
          <button
            className="login-trigger"
            type="button"
            ref={botaoLoginRef}
            onClick={() => {
              setMensagemLogin('')
              setLoginAberto(true)
            }}
          >
            Entrar
          </button>
          <a className="header-action" href="#parceria">Anunciar meu espaço</a>
        </div>
      </header>

      <main>
        <section className="hero" id="inicio">
          <div className="hero-copy">
            <span className="eyebrow">Hotéis, creches e pet sitters em um só lugar</span>
            <h1>Encontre um lugar onde seu pet se sinta em casa.</h1>
            <p>
              Conheça espaços e serviços, escolha a opção ideal para o seu pet
              e solicite a reserva diretamente ao prestador.
            </p>
            <div className="hero-actions">
              <a className="primary-action" href="#espacos">Encontrar hospedagem</a>
              <a className="secondary-action" href="#parceria">Quero oferecer hospedagem</a>
            </div>
            <ul className="trust-list" aria-label="Diferenciais do PetHotel">
              <li><span aria-hidden="true">✓</span> Opções para cães e gatos</li>
              <li><span aria-hidden="true">✓</span> Reserva solicitada pela plataforma</li>
            </ul>
          </div>

          <div className="hero-media">
            <img
              src={heroPetHotel}
              alt="Cão e gato descansando juntos em um ambiente acolhedor"
            />
            <div className="hero-note">
              <span aria-hidden="true">♡</span>
              <div>
                <strong>Bem-estar em primeiro lugar</strong>
                <small>Diferentes opções para cada pet</small>
              </div>
            </div>
          </div>
        </section>

        <section className="benefits-section" aria-labelledby="benefits-title">
          <div className="section-heading centered">
            <span className="eyebrow">Uma plataforma, diferentes possibilidades</span>
            <h2 id="benefits-title">Quem oferece cuidado encontra quem precisa.</h2>
            <p>
              O PetHotel aproxima tutores de diferentes prestadores e organiza
              a jornada da descoberta ao acompanhamento da hospedagem.
            </p>
          </div>

          <div className="benefits-grid">
            {beneficios.map((beneficio) => (
              <article className="benefit-card" key={beneficio.titulo}>
                <span className="benefit-icon" aria-hidden="true">{beneficio.simbolo}</span>
                <h3>{beneficio.titulo}</h3>
                <p>{beneficio.descricao}</p>
              </article>
            ))}
          </div>
        </section>

        <section className="feature-section" id="espacos">
          <div className="feature-media">
            <img
              src={acomodacaoGatos}
              alt="Gato descansando em uma acomodação clara e confortável"
              loading="lazy"
            />
          </div>
          <div className="feature-copy">
            <span className="eyebrow">Espaços e serviços</span>
            <h2>Encontre uma opção que combine com o seu pet.</h2>
            <p>
              Hotéis, creches, hospedagens domiciliares e pet sitters podem
              apresentar seus serviços para tutores que procuram cuidado e segurança.
            </p>
            <ul className="detail-list">
              <li>Anúncios de diferentes tipos de prestadores</li>
              <li>Espécies aceitas, capacidade e disponibilidade</li>
              <li>Solicitação de reserva diretamente ao responsável</li>
            </ul>
            <div className={`species-panel ${especies.estado}`} aria-live="polite">
              <strong>Espécies atendidas</strong>
              {especies.estado === 'carregando' && <p>Consultando a plataforma...</p>}
              {especies.estado === 'pronto' && (
                <ul aria-label="Espécies disponíveis">
                  {especies.dados.map((especie) => (
                    <li key={especie.id}>{especie.nome}</li>
                  ))}
                </ul>
              )}
              {especies.estado === 'erro' && (
                <div className="species-error">
                  <p>{especies.mensagem}</p>
                  <button type="button" onClick={tentarEspeciesNovamente}>
                    Tentar novamente
                  </button>
                </div>
              )}
            </div>
          </div>
        </section>

        <section className="feature-section reverse" id="cuidados">
          <div className="feature-media">
            <img
              src={cuidadoPetHotel}
              alt="Pet sitter oferecendo atenção a um cão em área externa segura"
              loading="lazy"
            />
          </div>
          <div className="feature-copy">
            <span className="eyebrow">Reserva organizada</span>
            <h2>As informações importantes acompanham cada solicitação.</h2>
            <p>
              Cada reserva reúne o período, os animais selecionados, o valor total
              e a situação da solicitação até sua finalização.
            </p>
            <div className="care-tags" aria-label="Informações da reserva">
              <span>Período</span>
              <span>Animais</span>
              <span>Valor da diária</span>
              <span>Status</span>
            </div>
          </div>
        </section>

        <section className="partner-section" id="parceria" aria-labelledby="partner-title">
          <div className="partner-heading">
            <span className="eyebrow">Para prestadores</span>
            <h2 id="partner-title">Uma parceria construída antes do primeiro anúncio.</h2>
            <p>
              A equipe conhece o serviço, alinha as condições e formaliza o contrato.
              Só depois o prestador e seus espaços são cadastrados pela administração.
            </p>
          </div>
          <ol className="partner-steps">
            <li><span>01</span><strong>Conversa inicial</strong></li>
            <li><span>02</span><strong>Análise e contrato</strong></li>
            <li><span>03</span><strong>Cadastro e ativação</strong></li>
          </ol>
        </section>

        <section className="steps-section" id="como-funciona" aria-labelledby="steps-title">
          <div className="section-heading centered">
            <span className="eyebrow">Como funciona</span>
            <h2 id="steps-title">Do anúncio ao reencontro, tudo em um só lugar.</h2>
          </div>

          <div className="steps-grid">
            {etapas.map((etapa) => (
              <article className="step-card" key={etapa.numero}>
                <span>{etapa.numero}</span>
                <h3>{etapa.titulo}</h3>
                <p>{etapa.descricao}</p>
              </article>
            ))}
          </div>
        </section>

        <section className="closing-section">
          <span className="eyebrow">PetHotel</span>
          <h2>Aqui seu pet se sente em casa.</h2>
          <a className="primary-action light" href="#inicio">Voltar ao início</a>
        </section>
      </main>

      <footer className="site-footer">
        <div className="footer-brand">
          <span className="brand-mark" aria-hidden="true">P</span>
          <div>
            <strong>PetHotel</strong>
          </div>
        </div>
        <p>Projeto acadêmico de Desenvolvimento Full Stack com React e Spring Boot.</p>
        <div className="connection-area">
          <div
            className={`connection-status ${conexao.estado}`}
            role="status"
            aria-live="polite"
          >
            <span className="status-dot" aria-hidden="true" />
            <span>{rotuloConexao}</span>
          </div>
          {conexao.estado === 'offline' && (
            <button
              className="status-retry"
              type="button"
              onClick={tentarNovamente}
            >
              Tentar novamente
            </button>
          )}
        </div>
      </footer>

      {loginAberto && (
        <div
          className="login-overlay"
          onMouseDown={(evento) => {
            if (evento.target === evento.currentTarget) {
              setLoginAberto(false)
            }
          }}
        >
          <section
            className="login-dialog"
            role="dialog"
            aria-modal="true"
            aria-labelledby="login-title"
          >
            <div className="login-visual">
              <img src={heroPetHotel} alt="" />
              <div className="login-visual-shade" />
              <div className="login-visual-content">
                <span className="login-brand-mark" aria-hidden="true">P</span>
                <div>
                  <span className="eyebrow">PetHotel</span>
                  <h2>O cuidado continua daqui.</h2>
                  <p>Acompanhe reservas, anúncios e os detalhes de cada estadia.</p>
                </div>
              </div>
            </div>

            <div className="login-content">
              <button
                className="login-close"
                type="button"
                aria-label="Fechar tela de login"
                onClick={() => setLoginAberto(false)}
              >
                ×
              </button>

              <div className="login-heading">
                <span className="eyebrow">Bem-vindo de volta</span>
                <h2 id="login-title">Entre na sua conta</h2>
                <p>O acesso é único para tutores, prestadores e administração.</p>
              </div>

              <form
                className="login-form"
                onSubmit={(evento) => {
                  evento.preventDefault()
                  setMensagemLogin('Login demonstrativo nesta etapa do projeto.')
                }}
              >
                <label htmlFor="login-email">E-mail</label>
                <input
                  id="login-email"
                  name="email"
                  type="email"
                  ref={campoEmailRef}
                  autoComplete="email"
                  placeholder="voce@exemplo.com"
                  required
                />

                <div className="password-label">
                  <label htmlFor="login-password">Senha</label>
                  <span>Use sua senha cadastrada</span>
                </div>
                <input
                  id="login-password"
                  name="password"
                  type="password"
                  autoComplete="current-password"
                  placeholder="Digite sua senha"
                  minLength="6"
                  required
                />

                <label className="remember-login">
                  <input type="checkbox" name="remember" />
                  <span>Manter minha conta conectada</span>
                </label>

                <button className="login-submit" type="submit">Entrar na plataforma</button>

                {mensagemLogin && (
                  <p className="login-feedback" role="status">{mensagemLogin}</p>
                )}
              </form>

              <p className="login-register">
                Ainda não tem cadastro?{' '}
                <button type="button" onClick={abrirCadastro}>
                  Crie sua conta
                </button>
              </p>
            </div>
          </section>
        </div>
      )}

      {cadastroAberto && (
        <CadastroUsuarioDialog
          onFechar={() => setCadastroAberto(false)}
        />
      )}
    </div>
  )
}

export default App
