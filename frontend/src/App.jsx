import { useEffect, useRef, useState } from 'react'
import acomodacaoGatos from './assets/acomodacao-gatos.png'
import cuidadoPetHotel from './assets/cuidado-pethotel.png'
import heroPetHotel from './assets/hero-pethotel.png'
import { ROTULOS_PERFIL } from './areaInterna.js'
import AreaInternaDialog from './components/AreaInternaDialog.jsx'
import CadastroUsuarioDialog from './components/CadastroUsuarioDialog.jsx'
import CatalogoDialog from './components/CatalogoDialog.jsx'
import GerenciarAnimaisDialog from './components/GerenciarAnimaisDialog.jsx'
import GerenciarAnunciosDialog from './components/GerenciarAnunciosDialog.jsx'
import GerenciarAnfitrioesDialog from './components/GerenciarAnfitrioesDialog.jsx'
import Icon from './components/Icon.jsx'
import LoginDialog from './components/LoginDialog.jsx'
import MinhasReservasDialog from './components/MinhasReservasDialog.jsx'
import ReservasRecebidasDialog from './components/ReservasRecebidasDialog.jsx'
import {
  AutenticacaoServiceError,
  consultarUsuarioAtual,
  logout,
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

function obterTokenRecuperacao() {
  if (typeof window === 'undefined') return ''
  return new URLSearchParams(window.location.hash.slice(1)).get('recuperacao') ?? ''
}

function App() {
  const [conexao, setConexao] = useState({ estado: 'carregando' })
  const [tokenRecuperacao, setTokenRecuperacao] = useState(obterTokenRecuperacao)
  const [loginAberto, setLoginAberto] = useState(Boolean(tokenRecuperacao))
  const [cadastroAberto, setCadastroAberto] = useState(false)
  const [administracaoAberta, setAdministracaoAberta] = useState(false)
  const [animaisAbertos, setAnimaisAbertos] = useState(false)
  const [anunciosAbertos, setAnunciosAbertos] = useState(false)
  const [catalogoAberto, setCatalogoAberto] = useState(false)
  const [reservasAbertas, setReservasAbertas] = useState(false)
  const [reservasRecebidasAbertas, setReservasRecebidasAbertas] = useState(false)
  const [areaInternaAberta, setAreaInternaAberta] = useState(false)
  const [enviandoLogout, setEnviandoLogout] = useState(false)
  const [mensagemSessao, setMensagemSessao] = useState('')
  const [sessao, setSessao] = useState({ estado: 'carregando', usuario: null })
  const botaoLoginRef = useRef(null)
  const botaoAreaRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    obterEstadoConexao(controller.signal).then((estado) => estado && setConexao(estado))
    return () => controller.abort()
  }, [])

  useEffect(() => {
    const controller = new AbortController()
    consultarUsuarioAtual({ signal: controller.signal })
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
    setLoginAberto(true)
  }

  const concluirRecuperacao = () => {
    setTokenRecuperacao('')
    setSessao({ estado: 'anonima', usuario: null })
    const url = new URL(window.location.href)
    url.hash = ''
    window.history.replaceState({}, '', `${url.pathname}${url.search}`)
  }

  const encerrarSessao = async () => {
    setEnviandoLogout(true)
    setMensagemSessao('')

    try {
      await logout()
      setCadastroAberto(false)
      setAdministracaoAberta(false)
      setAnimaisAbertos(false)
      setAnunciosAbertos(false)
      setCatalogoAberto(false)
      setReservasAbertas(false)
      setReservasRecebidasAbertas(false)
      setAreaInternaAberta(false)
      setSessao({ estado: 'anonima', usuario: null })
    } catch (erro) {
      setMensagemSessao(
        erro instanceof AutenticacaoServiceError
          ? erro.message
          : 'Não foi possível sair da plataforma.',
      )
    } finally {
      setEnviandoLogout(false)
    }
  }

  const rotuloConexao = {
    carregando: 'Verificando conexão com a plataforma',
    online: conexao.dados?.mensagem ?? 'Plataforma conectada',
    offline: conexao.mensagem ?? 'Backend indisponível',
  }[conexao.estado]

  const abrirAcaoInterna = (acao) => {
    const abrir = {
      catalogo: setCatalogoAberto,
      animais: setAnimaisAbertos,
      reservas: setReservasAbertas,
      conta: setCadastroAberto,
      anuncios: setAnunciosAbertos,
      'reservas-recebidas': setReservasRecebidasAbertas,
      anfitrioes: setAdministracaoAberta,
    }[acao]

    if (abrir) {
      setAreaInternaAberta(false)
      abrir(true)
    }
  }

  const fecharRecursoInterno = (fechar) => {
    fechar(false)
    if (sessao.estado === 'autenticada') setAreaInternaAberta(true)
  }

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
              <div className="authenticated-actions">
                <button
                  className="session-trigger"
                  type="button"
                  onClick={() => setAreaInternaAberta(true)}
                  title="Abrir minha área"
                >
                  <span>{ROTULOS_PERFIL[sessao.usuario.perfil]}</span>
                  <strong>{sessao.usuario.nome}</strong>
                </button>
                <button
                  ref={botaoAreaRef}
                  className="workspace-trigger"
                  type="button"
                  onClick={() => setAreaInternaAberta(true)}
                >
                  Minha área
                </button>
                <button
                  className="logout-trigger"
                  type="button"
                  onClick={encerrarSessao}
                  disabled={enviandoLogout}
                >
                  {enviandoLogout ? 'Saindo...' : 'Sair'}
                </button>
                {mensagemSessao && <p className="session-feedback" role="alert">{mensagemSessao}</p>}
              </div>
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
        <LoginDialog
          onFechar={() => setLoginAberto(false)}
          onAbrirCadastro={abrirCadastro}
          onAutenticado={(usuario) => {
            setSessao({ estado: 'autenticada', usuario })
            setLoginAberto(false)
            setAreaInternaAberta(true)
          }}
          onRecuperacaoConcluida={concluirRecuperacao}
          retornarFocoRef={botaoLoginRef}
          tokenRecuperacao={tokenRecuperacao}
        />
      )}
      {cadastroAberto && (
        <CadastroUsuarioDialog
          tutorInicial={sessao.usuario?.perfil === 'TUTOR' ? sessao.usuario : null}
          onFechar={() => fecharRecursoInterno(setCadastroAberto)}
          onAutenticado={(usuario) => setSessao({ estado: 'autenticada', usuario })}
          onTutorAtualizado={(tutor) => setSessao((atual) => ({
            ...atual,
            usuario: { ...atual.usuario, nome: tutor.nome, email: tutor.email },
          }))}
          onContaInativada={() => {
            setAreaInternaAberta(false)
            setSessao({ estado: 'anonima', usuario: null })
          }}
        />
      )}
      {administracaoAberta && (
        <GerenciarAnfitrioesDialog onFechar={() => fecharRecursoInterno(setAdministracaoAberta)} />
      )}
      {animaisAbertos && (
        <GerenciarAnimaisDialog onFechar={() => fecharRecursoInterno(setAnimaisAbertos)} />
      )}
      {anunciosAbertos && (
        <GerenciarAnunciosDialog onFechar={() => fecharRecursoInterno(setAnunciosAbertos)} />
      )}
      {catalogoAberto && (
        <CatalogoDialog
          onFechar={() => fecharRecursoInterno(setCatalogoAberto)}
          onGerenciarAnimais={() => {
            setCatalogoAberto(false)
            setAnimaisAbertos(true)
          }}
        />
      )}
      {reservasAbertas && (
        <MinhasReservasDialog onFechar={() => fecharRecursoInterno(setReservasAbertas)} />
      )}
      {reservasRecebidasAbertas && (
        <ReservasRecebidasDialog
          onFechar={() => fecharRecursoInterno(setReservasRecebidasAbertas)}
        />
      )}
      {areaInternaAberta && sessao.estado === 'autenticada' && (
        <AreaInternaDialog
          usuario={sessao.usuario}
          onFechar={() => setAreaInternaAberta(false)}
          onAbrirAcao={abrirAcaoInterna}
          retornarFocoRef={botaoAreaRef}
        />
      )}
    </div>
  )
}

export default App
