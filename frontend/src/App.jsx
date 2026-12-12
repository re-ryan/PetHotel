import { useEffect, useMemo, useRef, useState } from 'react'
import acomodacaoGatos from './assets/acomodacao-gatos.png'
import cuidadoPetHotel from './assets/cuidado-pethotel.png'
import heroPetHotel from './assets/hero-pethotel.png'
import CadastroUsuarioDialog from './components/CadastroUsuarioDialog.jsx'
import { EspecieServiceError, listarEspecies } from './services/especieService.js'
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
    icone: 'home',
  },
  {
    tipo: 'CRECHE',
    rotulo: 'Creche',
    titulo: 'Cuidado e companhia durante o dia',
    descricao: 'Uma opção para tutores que procuram rotina, atenção e um ambiente protegido.',
    imagem: acomodacaoGatos,
    imagemAlt: 'Gato descansando em uma acomodação clara e confortável',
    detalhes: ['Período diurno', 'Capacidade controlada'],
    icone: 'sun',
  },
  {
    tipo: 'PET_SITTING',
    rotulo: 'Pet sitter',
    titulo: 'Atenção individual para cada pet',
    descricao: 'Cuidado oferecido por anfitriões contratados e cadastrados pela administração.',
    imagem: cuidadoPetHotel,
    imagemAlt: 'Pet sitter oferecendo atenção a um cão em uma área externa segura',
    detalhes: ['Cuidado individual', 'Anfitrião contratado'],
    icone: 'heart',
  },
]

const etapas = [
  ['01', 'Encontre', 'Consulte hotéis, creches e pet sitters em um só lugar.'],
  ['02', 'Escolha', 'Compare o serviço, as espécies aceitas e a disponibilidade.'],
  ['03', 'Solicite', 'Selecione seus animais e envie a solicitação de reserva.'],
  ['04', 'Acompanhe', 'Tutor e anfitrião acompanham a situação até a finalização.'],
]

function Icon({ name, size = 20 }) {
  const paths = {
    paw: <><circle cx="7" cy="7" r="2" /><circle cx="12" cy="5" r="2" /><circle cx="17" cy="7" r="2" /><circle cx="19" cy="12" r="2" /><path d="M7.8 13.2c1.2-2.1 2.5-3.2 4.2-3.2s3 1.1 4.2 3.2c1.4 2.5-.2 5.8-3.1 5.8h-2.2c-2.9 0-4.5-3.3-3.1-5.8Z" /></>,
    search: <><circle cx="11" cy="11" r="6" /><path d="m16 16 4 4" /></>,
    grid: <><rect x="4" y="4" width="6" height="6" rx="1" /><rect x="14" y="4" width="6" height="6" rx="1" /><rect x="4" y="14" width="6" height="6" rx="1" /><rect x="14" y="14" width="6" height="6" rx="1" /></>,
    home: <><path d="m4 11 8-7 8 7" /><path d="M6.5 10v10h11V10M10 20v-6h4v6" /></>,
    sun: <><circle cx="12" cy="12" r="4" /><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4" /></>,
    heart: <path d="M20.8 5.8c-2.2-2.3-5.8-1.9-7.7.5L12 7.7l-1.1-1.4c-1.9-2.4-5.5-2.8-7.7-.5-2 2.1-1.9 5.5.1 7.5L12 22l8.7-8.7c2-2 2.1-5.4.1-7.5Z" />,
    shield: <><path d="M12 3 5 6v5c0 4.6 2.8 8 7 10 4.2-2 7-5.4 7-10V6l-7-3Z" /><path d="m9 12 2 2 4-4" /></>,
    map: <><path d="m3 6 6-3 6 3 6-3v15l-6 3-6-3-6 3V6Z" /><path d="M9 3v15M15 6v15" /></>,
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

async function obterEstadoEspecies(signal) {
  try {
    const dados = await listarEspecies({ signal })
    return { estado: 'pronto', dados }
  } catch (erro) {
    if (erro?.name === 'AbortError') return null
    const mensagem = erro instanceof EspecieServiceError ? erro.message : 'Não foi possível consultar as espécies.'
    return { estado: 'erro', mensagem }
  }
}

function App() {
  const [conexao, setConexao] = useState({ estado: 'carregando' })
  const [especies, setEspecies] = useState({ estado: 'carregando', dados: [] })
  const [loginAberto, setLoginAberto] = useState(false)
  const [cadastroAberto, setCadastroAberto] = useState(false)
  const [mensagemLogin, setMensagemLogin] = useState('')
  const [localBusca, setLocalBusca] = useState('')
  const [servicoBusca, setServicoBusca] = useState('TODOS')
  const [especieBusca, setEspecieBusca] = useState('TODAS')
  const [servicoSelecionado, setServicoSelecionado] = useState('TODOS')
  const [mensagemBusca, setMensagemBusca] = useState('')
  const botaoLoginRef = useRef(null)
  const campoEmailRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    obterEstadoConexao(controller.signal).then((estado) => estado && setConexao(estado))
    obterEstadoEspecies(controller.signal).then((estado) => estado && setEspecies(estado))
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

  const servicosVisiveis = useMemo(() => {
    if (servicoSelecionado === 'TODOS') return servicos
    return servicos.filter((servico) => servico.tipo === servicoSelecionado)
  }, [servicoSelecionado])

  const tentarNovamente = async () => {
    setConexao({ estado: 'carregando' })
    const estado = await obterEstadoConexao()
    if (estado) setConexao(estado)
  }

  const tentarEspeciesNovamente = async () => {
    setEspecies({ estado: 'carregando', dados: [] })
    const estado = await obterEstadoEspecies()
    if (estado) setEspecies(estado)
  }

  const abrirCadastro = () => {
    setLoginAberto(false)
    setCadastroAberto(true)
  }

  const selecionarServico = (tipo) => {
    setServicoSelecionado(tipo)
    setServicoBusca(tipo)
    setMensagemBusca('')
  }

  const buscar = (evento) => {
    evento.preventDefault()
    setServicoSelecionado(servicoBusca)
    const servico = servicoBusca === 'TODOS' ? 'todas as modalidades' : servicos.find((item) => item.tipo === servicoBusca)?.rotulo.toLowerCase()
    const local = localBusca.trim() ? ` em ${localBusca.trim()}` : ''
    const especie = especieBusca === 'TODAS' ? '' : ` para ${especies.dados.find((item) => String(item.id) === especieBusca)?.nome ?? 'seu pet'}`
    setMensagemBusca(`Exibindo ${servico}${local}${especie}.`)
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
            <a className="active" href="#explorar">Explorar</a>
            <a href="#parceria">Seja um anfitrião</a>
            <a href="#como-funciona">Como funciona</a>
          </nav>
          <div className="header-actions">
            <button className="login-trigger" type="button" ref={botaoLoginRef} onClick={() => { setMensagemLogin(''); setLoginAberto(true) }}>Entrar</button>
            <button className="create-account" type="button" onClick={abrirCadastro}>Criar conta</button>
          </div>
        </div>

        <form className="search-bar" onSubmit={buscar} aria-label="Explorar serviços">
          <label className="search-field">
            <span>Onde</span>
            <input value={localBusca} onChange={(evento) => setLocalBusca(evento.target.value)} placeholder="Cidade ou estado" />
          </label>
          <label className="search-field">
            <span>Serviço</span>
            <select value={servicoBusca} onChange={(evento) => setServicoBusca(evento.target.value)}>
              <option value="TODOS">Qualquer serviço</option>
              {servicos.map((servico) => <option key={servico.tipo} value={servico.tipo}>{servico.rotulo}</option>)}
            </select>
          </label>
          <label className="search-field">
            <span>Seu pet</span>
            <select value={especieBusca} onChange={(evento) => setEspecieBusca(evento.target.value)} disabled={especies.estado !== 'pronto'}>
              <option value="TODAS">{especies.estado === 'carregando' ? 'Consultando espécies...' : 'Todos os pets'}</option>
              {especies.dados.map((especie) => <option key={especie.id} value={especie.id}>{especie.nome}</option>)}
            </select>
          </label>
          <button className="search-submit" type="submit"><Icon name="search" size={17} /> Buscar</button>
        </form>

        <div className="category-strip">
          <div className="category-bar" aria-label="Tipos de serviço">
            <button className={servicoSelecionado === 'TODOS' ? 'active' : ''} type="button" onClick={() => selecionarServico('TODOS')}><span><Icon name="grid" /></span>Todos</button>
            {servicos.map((servico) => (
              <button className={servicoSelecionado === servico.tipo ? 'active' : ''} type="button" key={servico.tipo} onClick={() => selecionarServico(servico.tipo)}>
                <span><Icon name={servico.icone} /></span>{servico.rotulo}
              </button>
            ))}
          </div>
        </div>
      </header>

      <main id="inicio">
        <section className="explore-layout" id="explorar">
          <div className="listings-column">
            <div className="results-heading">
              <h1>{servicosVisiveis.length} {servicosVisiveis.length === 1 ? 'modalidade disponível' : 'modalidades disponíveis'}</h1>
              {mensagemBusca && <p className="search-message" role="status">{mensagemBusca}</p>}
            </div>

            <div className="service-grid">
              {servicosVisiveis.map((servico) => (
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
          </div>

          <aside className="map-section" aria-label="Área reservada para anúncios por região">
            <div className="map-canvas">
              <svg className="map-art" viewBox="0 0 800 900" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
                <rect width="800" height="900" fill="#F2EFE9" />
                <path d="M40 80Q180 50 240 160T170 310Q60 300 40 190Z" fill="#DCEAD9" />
                <path d="M520 460Q680 430 740 560T630 710Q500 670 520 460Z" fill="#DCEAD9" />
                <circle cx="380" cy="210" r="55" fill="#DCEAD9" />
                <path d="M-30 620C180 590 290 720 480 740C640 755 740 820 840 860V930H-30Z" fill="#CFE2EC" />
                <path d="M650-20C630 140 710 240 830 310V-20Z" fill="#CFE2EC" />
                <g stroke="#FFF" strokeWidth="7" fill="none" strokeLinecap="round"><path d="M0 140 800 190M0 340 800 310M0 490 800 530M160 0 190 900M350 0 320 900M560 0 590 900M180 150 570 515" /></g>
                <g stroke="#FFF" strokeWidth="13" fill="none" strokeLinecap="round"><path d="M-20 250Q380 270 820 220M440-20Q420 420 470 920M80 650Q410 560 790 640" /></g>
              </svg>
              <div className="map-label"><span /> Área de exploração</div>
              <div className="map-message">
                <span className="map-message-icon"><Icon name="map" size={24} /></span>
                <div><strong>Anúncios por região</strong><p>Os espaços disponíveis aparecerão aqui quando forem publicados.</p></div>
              </div>
              <div className={`species-card ${especies.estado}`} aria-live="polite">
                <span>Espécies na plataforma</span>
                {especies.estado === 'carregando' && <strong>Consultando...</strong>}
                {especies.estado === 'pronto' && <ul aria-label="Espécies disponíveis">{especies.dados.map((especie) => <li key={especie.id}>{especie.nome}</li>)}</ul>}
                {especies.estado === 'erro' && <button type="button" onClick={tentarEspeciesNovamente}>Tentar novamente</button>}
              </div>
            </div>
          </aside>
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
              <form className="login-form" onSubmit={(evento) => { evento.preventDefault(); setMensagemLogin('Login demonstrativo nesta etapa do projeto.') }}>
                <label htmlFor="login-email">E-mail</label><input id="login-email" name="email" type="email" ref={campoEmailRef} autoComplete="email" placeholder="voce@exemplo.com" required />
                <div className="password-label"><label htmlFor="login-password">Senha</label><span>Use sua senha cadastrada</span></div>
                <input id="login-password" name="password" type="password" autoComplete="current-password" placeholder="Digite sua senha" minLength="6" required />
                <label className="remember-login"><input type="checkbox" name="remember" /><span>Manter minha conta conectada</span></label>
                <button className="login-submit" type="submit">Entrar na plataforma</button>{mensagemLogin && <p className="login-feedback" role="status">{mensagemLogin}</p>}
              </form>
              <p className="login-register">Ainda não tem cadastro? <button type="button" onClick={abrirCadastro}>Crie sua conta</button></p>
            </div>
          </section>
        </div>
      )}
      {cadastroAberto && <CadastroUsuarioDialog onFechar={() => setCadastroAberto(false)} />}
    </div>
  )
}

export default App
