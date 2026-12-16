import { useEffect, useRef, useState } from 'react'
import {
  AnfitriaoServiceError,
  alterarAtivacaoAnfitriao,
  atualizarAnfitriao,
  cadastrarAnfitriao,
  listarAnfitrioes,
} from '../services/anfitriaoService.js'

const FORMULARIO_INICIAL = {
  nome: '',
  email: '',
  senha: '',
  nomePublico: '',
  tipo: 'HOTEL',
  telefone: '',
  descricao: '',
}

const ROTULOS_TIPO = {
  HOTEL: 'Hotel',
  CRECHE: 'Creche',
  PET_SITTER: 'Pet sitter',
}

function ordenarAnfitrioes(anfitrioes) {
  return [...anfitrioes].sort((a, b) => (
    a.nomePublico.localeCompare(b.nomePublico, 'pt-BR') || a.id - b.id
  ))
}

function formularioDoAnfitriao(anfitriao) {
  return {
    nome: anfitriao.nome,
    email: anfitriao.email,
    senha: '',
    nomePublico: anfitriao.nomePublico,
    tipo: anfitriao.tipo,
    telefone: anfitriao.telefone,
    descricao: anfitriao.descricao ?? '',
  }
}

function GerenciarAnfitrioesDialog({ onFechar }) {
  const [anfitrioes, setAnfitrioes] = useState([])
  const [selecionado, setSelecionado] = useState(null)
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const [carregando, setCarregando] = useState(true)
  const [salvando, setSalvando] = useState(false)
  const [alterandoAtivacao, setAlterandoAtivacao] = useState(null)
  const [erro, setErro] = useState('')
  const [errosCampos, setErrosCampos] = useState({})
  const [mensagem, setMensagem] = useState('')
  const campoNomeRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    const overflowAnterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    listarAnfitrioes({ signal: controller.signal })
      .then((dados) => setAnfitrioes(ordenarAnfitrioes(dados)))
      .catch((falha) => {
        if (falha?.name !== 'AbortError') {
          setErro(falha instanceof AnfitriaoServiceError
            ? falha.message
            : 'Não foi possível carregar os anfitriões.')
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setCarregando(false)
      })

    const fecharComEscape = (evento) => {
      if (evento.key === 'Escape') onFechar()
    }
    document.addEventListener('keydown', fecharComEscape)

    return () => {
      controller.abort()
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
    }
  }, [onFechar])

  const limparMensagens = () => {
    setErro('')
    setErrosCampos({})
    setMensagem('')
  }

  const iniciarCadastro = () => {
    setSelecionado(null)
    setFormulario(FORMULARIO_INICIAL)
    limparMensagens()
    window.requestAnimationFrame(() => campoNomeRef.current?.focus())
  }

  const iniciarEdicao = (anfitriao) => {
    setSelecionado(anfitriao)
    setFormulario(formularioDoAnfitriao(anfitriao))
    limparMensagens()
    window.requestAnimationFrame(() => campoNomeRef.current?.focus())
  }

  const atualizarCampo = (evento) => {
    const { name, value } = evento.target
    setFormulario((atual) => ({ ...atual, [name]: value }))
    setErrosCampos((atuais) => ({ ...atuais, [name]: undefined }))
    setErro('')
    setMensagem('')
  }

  const substituirNaLista = (anfitriao) => {
    setAnfitrioes((atuais) => ordenarAnfitrioes([
      ...atuais.filter((item) => item.id !== anfitriao.id),
      anfitriao,
    ]))
  }

  const salvar = async (evento) => {
    evento.preventDefault()
    setSalvando(true)
    limparMensagens()

    try {
      const anfitriao = selecionado
        ? await atualizarAnfitriao(selecionado.id, formulario)
        : await cadastrarAnfitriao(formulario)
      substituirNaLista(anfitriao)
      setSelecionado(anfitriao)
      setFormulario(formularioDoAnfitriao(anfitriao))
      setMensagem(selecionado
        ? 'Dados do anfitrião atualizados.'
        : 'Anfitrião cadastrado e acesso criado com sucesso.')
    } catch (falha) {
      if (falha instanceof AnfitriaoServiceError) {
        setErro(falha.message)
        setErrosCampos(falha.campos)
      } else {
        setErro('Não foi possível salvar o anfitrião.')
      }
    } finally {
      setSalvando(false)
    }
  }

  const alterarAtivacao = async (anfitriao) => {
    setAlterandoAtivacao(anfitriao.id)
    limparMensagens()

    try {
      const atualizado = await alterarAtivacaoAnfitriao(anfitriao.id, !anfitriao.ativo)
      substituirNaLista(atualizado)
      if (selecionado?.id === atualizado.id) {
        setSelecionado(atualizado)
        setFormulario(formularioDoAnfitriao(atualizado))
      }
      setMensagem(atualizado.ativo
        ? 'Acesso do anfitrião reativado. Um novo login será necessário.'
        : 'Acesso do anfitrião inativado e tokens anteriores invalidados.')
    } catch (falha) {
      setErro(falha instanceof AnfitriaoServiceError
        ? falha.message
        : 'Não foi possível alterar a situação do anfitrião.')
    } finally {
      setAlterandoAtivacao(null)
    }
  }

  return (
    <div
      className="admin-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="admin-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="admin-title"
      >
        <header className="admin-heading">
          <div>
            <span className="eyebrow">Administração</span>
            <h2 id="admin-title">Anfitriões contratados</h2>
            <p>Crie o acesso somente depois da contratação e mantenha os dados comerciais.</p>
          </div>
          <button type="button" aria-label="Fechar administração" onClick={onFechar}>×</button>
        </header>

        <div className="admin-content">
          <aside className="host-list-panel" aria-label="Anfitriões cadastrados">
            <div className="host-list-heading">
              <div><strong>Anfitriões</strong><span>{anfitrioes.length} cadastrados</span></div>
              <button type="button" onClick={iniciarCadastro}>Novo anfitrião</button>
            </div>

            {carregando && <p className="admin-empty">Carregando anfitriões...</p>}
            {!carregando && anfitrioes.length === 0 && (
              <p className="admin-empty">Nenhum anfitrião foi cadastrado.</p>
            )}

            <div className="host-list">
              {anfitrioes.map((anfitriao) => (
                <article
                  className={`host-list-item ${selecionado?.id === anfitriao.id ? 'selected' : ''}`}
                  key={anfitriao.id}
                >
                  <button type="button" className="host-select" onClick={() => iniciarEdicao(anfitriao)}>
                    <span className={`host-status ${anfitriao.ativo ? 'active' : 'inactive'}`}>
                      {anfitriao.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                    <strong>{anfitriao.nomePublico}</strong>
                    <small>{ROTULOS_TIPO[anfitriao.tipo]} · {anfitriao.nome}</small>
                  </button>
                  <button
                    type="button"
                    className="host-activation"
                    onClick={() => alterarAtivacao(anfitriao)}
                    disabled={alterandoAtivacao === anfitriao.id}
                  >
                    {alterandoAtivacao === anfitriao.id
                      ? 'Salvando...'
                      : anfitriao.ativo ? 'Inativar' : 'Reativar'}
                  </button>
                </article>
              ))}
            </div>
          </aside>

          <div className="host-form-panel">
            <div className="host-form-heading">
              <span>{selecionado ? 'Editar anfitrião' : 'Novo anfitrião'}</span>
              <h3>{selecionado?.nomePublico ?? 'Criar acesso após contratação'}</h3>
            </div>

            <form className="host-form" onSubmit={salvar}>
              <div className="host-form-grid">
                <label>
                  Nome do responsável
                  <input
                    ref={campoNomeRef}
                    name="nome"
                    value={formulario.nome}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.nome)}
                    maxLength="100"
                    autoComplete="name"
                    required
                  />
                  {errosCampos.nome && <span className="field-error">{errosCampos.nome}</span>}
                </label>

                <label>
                  Nome público
                  <input
                    name="nomePublico"
                    value={formulario.nomePublico}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.nomePublico)}
                    maxLength="100"
                    required
                  />
                  {errosCampos.nomePublico && <span className="field-error">{errosCampos.nomePublico}</span>}
                </label>

                <label>
                  E-mail de acesso
                  <input
                    name="email"
                    type="email"
                    value={formulario.email}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.email)}
                    maxLength="150"
                    autoComplete="email"
                    required
                  />
                  {errosCampos.email && <span className="field-error">{errosCampos.email}</span>}
                </label>

                {!selecionado && (
                  <label>
                    Senha inicial
                    <input
                      name="senha"
                      type="password"
                      value={formulario.senha}
                      onChange={atualizarCampo}
                      aria-invalid={Boolean(errosCampos.senha)}
                      minLength="8"
                      maxLength="72"
                      autoComplete="new-password"
                      required
                    />
                    {errosCampos.senha && <span className="field-error">{errosCampos.senha}</span>}
                  </label>
                )}

                <label>
                  Tipo
                  <select name="tipo" value={formulario.tipo} onChange={atualizarCampo} required>
                    <option value="HOTEL">Hotel</option>
                    <option value="CRECHE">Creche</option>
                    <option value="PET_SITTER">Pet sitter</option>
                  </select>
                  {errosCampos.tipo && <span className="field-error">{errosCampos.tipo}</span>}
                </label>

                <label>
                  Telefone
                  <input
                    name="telefone"
                    type="tel"
                    value={formulario.telefone}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.telefone)}
                    minLength="8"
                    maxLength="20"
                    autoComplete="tel"
                    required
                  />
                  {errosCampos.telefone && <span className="field-error">{errosCampos.telefone}</span>}
                </label>
              </div>

              <label>
                Descrição
                <textarea
                  name="descricao"
                  value={formulario.descricao}
                  onChange={atualizarCampo}
                  aria-invalid={Boolean(errosCampos.descricao)}
                  maxLength="1000"
                  rows="4"
                />
                {errosCampos.descricao && <span className="field-error">{errosCampos.descricao}</span>}
              </label>

              <div className="host-form-actions">
                <button type="submit" disabled={salvando}>
                  {salvando ? 'Salvando...' : selecionado ? 'Salvar alterações' : 'Cadastrar anfitrião'}
                </button>
                {selecionado && <button type="button" onClick={iniciarCadastro}>Cancelar edição</button>}
              </div>
            </form>

            {erro && <p className="admin-message error" role="alert">{erro}</p>}
            {mensagem && <p className="admin-message success" role="status">{mensagem}</p>}
          </div>
        </div>
      </section>
    </div>
  )
}

export default GerenciarAnfitrioesDialog
