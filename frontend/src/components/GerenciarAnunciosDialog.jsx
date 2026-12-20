import { useEffect, useRef, useState } from 'react'
import {
  AnuncioServiceError,
  alterarAtivacaoAnuncio,
  alterarDisponibilidadeAnuncio,
  atualizarAnuncio,
  cadastrarAnuncio,
  enviarFotoAnuncio,
  excluirFotoAnuncio,
  listarAnuncios,
} from '../services/anuncioService.js'
import { listarEspecies } from '../services/especieService.js'

const FORMULARIO_INICIAL = {
  nome: '',
  descricao: '',
  tipoServico: 'HOTEL',
  cidade: '',
  estado: '',
  capacidadeMaxima: '',
  valorDiaria: '',
  idEspecies: [],
}

const ROTULOS_SERVICO = {
  HOTEL: 'Hotel',
  CRECHE: 'Creche',
  PET_SITTING: 'Pet sitting',
}

const FORMATADOR_MOEDA = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
})

function ordenarAnuncios(anuncios) {
  return [...anuncios].sort((a, b) => (
    Number(b.ativo) - Number(a.ativo)
    || a.nome.localeCompare(b.nome, 'pt-BR')
    || a.id - b.id
  ))
}

function formularioDoAnuncio(anuncio) {
  return {
    nome: anuncio.nome,
    descricao: anuncio.descricao,
    tipoServico: anuncio.tipoServico,
    cidade: anuncio.cidade,
    estado: anuncio.estado,
    capacidadeMaxima: String(anuncio.capacidadeMaxima),
    valorDiaria: String(anuncio.valorDiaria),
    idEspecies: anuncio.especiesAceitas.map((especie) => String(especie.id)),
  }
}

function GerenciarAnunciosDialog({ onFechar }) {
  const [anuncios, setAnuncios] = useState([])
  const [especies, setEspecies] = useState([])
  const [selecionado, setSelecionado] = useState(null)
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const [carregando, setCarregando] = useState(true)
  const [salvando, setSalvando] = useState(false)
  const [alterandoSituacao, setAlterandoSituacao] = useState(null)
  const [arquivoFoto, setArquivoFoto] = useState(null)
  const [descricaoFoto, setDescricaoFoto] = useState('')
  const [enviandoFoto, setEnviandoFoto] = useState(false)
  const [removendoFoto, setRemovendoFoto] = useState(null)
  const [erro, setErro] = useState('')
  const [errosCampos, setErrosCampos] = useState({})
  const [mensagem, setMensagem] = useState('')
  const campoNomeRef = useRef(null)
  const campoArquivoRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    const overflowAnterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    Promise.all([
      listarAnuncios({ signal: controller.signal }),
      listarEspecies({ signal: controller.signal }),
    ])
      .then(([anunciosRecebidos, especiesRecebidas]) => {
        setAnuncios(ordenarAnuncios(anunciosRecebidos))
        setEspecies(especiesRecebidas)
      })
      .catch((falha) => {
        if (falha?.name !== 'AbortError') {
          setErro(falha instanceof AnuncioServiceError
            ? falha.message
            : 'Não foi possível carregar seus anúncios.')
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
    setArquivoFoto(null)
    setDescricaoFoto('')
    limparMensagens()
    window.requestAnimationFrame(() => campoNomeRef.current?.focus())
  }

  const iniciarEdicao = (anuncio) => {
    setSelecionado(anuncio)
    setFormulario(formularioDoAnuncio(anuncio))
    setArquivoFoto(null)
    setDescricaoFoto('')
    limparMensagens()
    window.requestAnimationFrame(() => campoNomeRef.current?.focus())
  }

  const atualizarCampo = (evento) => {
    const { name, value } = evento.target
    setFormulario((atual) => ({
      ...atual,
      [name]: name === 'estado' ? value.toUpperCase() : value,
    }))
    setErrosCampos((atuais) => ({ ...atuais, [name]: undefined }))
    setErro('')
    setMensagem('')
  }

  const alternarEspecie = (evento) => {
    const { checked, value } = evento.target
    setFormulario((atual) => ({
      ...atual,
      idEspecies: checked
        ? [...atual.idEspecies, value]
        : atual.idEspecies.filter((id) => id !== value),
    }))
    setErrosCampos((atuais) => ({ ...atuais, idEspecies: undefined }))
    setErro('')
    setMensagem('')
  }

  const substituirNaLista = (anuncio) => {
    setAnuncios((atuais) => ordenarAnuncios([
      ...atuais.filter((item) => item.id !== anuncio.id),
      anuncio,
    ]))
  }

  const salvar = async (evento) => {
    evento.preventDefault()
    setSalvando(true)
    limparMensagens()

    try {
      const anuncio = selecionado
        ? await atualizarAnuncio(selecionado.id, formulario)
        : await cadastrarAnuncio(formulario)
      substituirNaLista(anuncio)
      setSelecionado(anuncio)
      setFormulario(formularioDoAnuncio(anuncio))
      setMensagem(selecionado
        ? 'Dados do anúncio atualizados.'
        : `${anuncio.nome}: anúncio criado com sucesso.`)
    } catch (falha) {
      if (falha instanceof AnuncioServiceError) {
        setErro(falha.message)
        setErrosCampos(falha.campos)
      } else {
        setErro('Não foi possível salvar o anúncio.')
      }
    } finally {
      setSalvando(false)
    }
  }

  const alterarDisponibilidade = async (anuncio) => {
    setAlterandoSituacao(`${anuncio.id}:disponibilidade`)
    limparMensagens()
    try {
      const atualizado = await alterarDisponibilidadeAnuncio(anuncio.id, !anuncio.disponivel)
      substituirNaLista(atualizado)
      if (selecionado?.id === atualizado.id) setSelecionado(atualizado)
      setMensagem(atualizado.disponivel
        ? `${atualizado.nome} voltou a aceitar solicitações.`
        : `${atualizado.nome} parou de aceitar novas solicitações.`)
    } catch (falha) {
      setErro(falha instanceof AnuncioServiceError
        ? falha.message
        : 'Não foi possível alterar a disponibilidade do anúncio.')
    } finally {
      setAlterandoSituacao(null)
    }
  }

  const alterarAtivacao = async (anuncio) => {
    setAlterandoSituacao(`${anuncio.id}:ativacao`)
    limparMensagens()
    try {
      const atualizado = await alterarAtivacaoAnuncio(anuncio.id, !anuncio.ativo)
      substituirNaLista(atualizado)
      if (selecionado?.id === atualizado.id) setSelecionado(atualizado)
      setMensagem(atualizado.ativo
        ? `${atualizado.nome} foi reativado.`
        : `${atualizado.nome} foi inativado e permanece no histórico.`)
    } catch (falha) {
      setErro(falha instanceof AnuncioServiceError
        ? falha.message
        : 'Não foi possível alterar a situação do anúncio.')
    } finally {
      setAlterandoSituacao(null)
    }
  }

  const enviarFoto = async () => {
    if (!selecionado || !arquivoFoto) return
    setEnviandoFoto(true)
    limparMensagens()
    try {
      const foto = await enviarFotoAnuncio(
        selecionado.id,
        arquivoFoto,
        descricaoFoto,
      )
      const atualizado = {
        ...selecionado,
        fotos: [...selecionado.fotos, foto].sort((a, b) => a.ordem - b.ordem || a.id - b.id),
      }
      substituirNaLista(atualizado)
      setSelecionado(atualizado)
      setArquivoFoto(null)
      setDescricaoFoto('')
      if (campoArquivoRef.current) campoArquivoRef.current.value = ''
      setMensagem('Fotografia adicionada ao anúncio.')
    } catch (falha) {
      setErro(falha instanceof AnuncioServiceError || falha instanceof TypeError
        ? falha.message
        : 'Não foi possível adicionar a fotografia.')
    } finally {
      setEnviandoFoto(false)
    }
  }

  const removerFoto = async (foto) => {
    if (!selecionado) return
    setRemovendoFoto(foto.id)
    limparMensagens()
    try {
      await excluirFotoAnuncio(selecionado.id, foto.id)
      const atualizado = {
        ...selecionado,
        fotos: selecionado.fotos.filter((item) => item.id !== foto.id),
      }
      substituirNaLista(atualizado)
      setSelecionado(atualizado)
      setMensagem('Fotografia removida do anúncio.')
    } catch (falha) {
      setErro(falha instanceof AnuncioServiceError
        ? falha.message
        : 'Não foi possível remover a fotografia.')
    } finally {
      setRemovendoFoto(null)
    }
  }

  return (
    <div
      className="listings-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="listings-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="listings-title"
      >
        <header className="listings-heading">
          <div>
            <span className="eyebrow">Área do anfitrião</span>
            <h2 id="listings-title">Meus anúncios</h2>
            <p>Organize os serviços, espécies aceitas e o recebimento de solicitações.</p>
          </div>
          <button type="button" aria-label="Fechar meus anúncios" onClick={onFechar}>×</button>
        </header>

        <div className="listings-content">
          <aside className="listings-list-panel" aria-label="Anúncios cadastrados">
            <div className="listings-list-heading">
              <div><strong>Anúncios</strong><span>{anuncios.length} cadastrados</span></div>
              <button type="button" onClick={iniciarCadastro}>Novo anúncio</button>
            </div>

            {carregando && <p className="listings-empty">Carregando seus anúncios...</p>}
            {!carregando && anuncios.length === 0 && (
              <p className="listings-empty">Você ainda não cadastrou nenhum anúncio.</p>
            )}

            <div className="listings-list">
              {anuncios.map((anuncio) => (
                <article
                  className={`listing-list-item ${selecionado?.id === anuncio.id ? 'selected' : ''}`}
                  key={anuncio.id}
                >
                  <button type="button" className="listing-select" onClick={() => iniciarEdicao(anuncio)}>
            {anuncio.fotos[0] && (
              <img
                className="listing-cover"
                src={anuncio.fotos[0].urlConteudo}
                alt=""
              />
            )}
                    <span className="listing-statuses">
                      <span className={`listing-status ${anuncio.ativo ? 'active' : 'inactive'}`}>
                        {anuncio.ativo ? 'Publicado' : 'Inativo'}
                      </span>
                      <span className={`listing-status ${anuncio.disponivel ? 'available' : 'paused'}`}>
                        {anuncio.disponivel ? 'Aceitando' : 'Pausado'}
                      </span>
                    </span>
                    <strong>{anuncio.nome}</strong>
                    <small>{ROTULOS_SERVICO[anuncio.tipoServico]} · {anuncio.cidade}/{anuncio.estado}</small>
                    <small>{FORMATADOR_MOEDA.format(anuncio.valorDiaria)} por animal/dia</small>
                  </button>
                  <div className="listing-actions">
                    <button
                      type="button"
                      onClick={() => alterarDisponibilidade(anuncio)}
                      disabled={alterandoSituacao !== null}
                    >
                      {alterandoSituacao === `${anuncio.id}:disponibilidade`
                        ? 'Salvando...'
                        : anuncio.disponivel ? 'Pausar solicitações' : 'Aceitar solicitações'}
                    </button>
                    <button
                      type="button"
                      onClick={() => alterarAtivacao(anuncio)}
                      disabled={alterandoSituacao !== null}
                    >
                      {alterandoSituacao === `${anuncio.id}:ativacao`
                        ? 'Salvando...'
                        : anuncio.ativo ? 'Inativar' : 'Reativar'}
                    </button>
                  </div>
                </article>
              ))}
            </div>
          </aside>

          <div className="listing-form-panel">
            <div className="listing-form-heading">
              <span>{selecionado ? 'Editar anúncio' : 'Novo anúncio'}</span>
              <h3>{selecionado?.nome ?? 'Qual serviço será anunciado?'}</h3>
            </div>

            <form className="listing-form" onSubmit={salvar}>
              <div className="listing-form-grid">
                <label>
                  Nome do anúncio
                  <input
                    ref={campoNomeRef}
                    name="nome"
                    value={formulario.nome}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.nome)}
                    maxLength="120"
                    required
                  />
                  {errosCampos.nome && <span className="field-error">{errosCampos.nome}</span>}
                </label>

                <label>
                  Tipo de serviço
                  <select name="tipoServico" value={formulario.tipoServico} onChange={atualizarCampo} required>
                    <option value="HOTEL">Hotel</option>
                    <option value="CRECHE">Creche</option>
                    <option value="PET_SITTING">Pet sitting</option>
                  </select>
                  {errosCampos.tipoServico && <span className="field-error">{errosCampos.tipoServico}</span>}
                </label>

                <label>
                  Cidade
                  <input
                    name="cidade"
                    value={formulario.cidade}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.cidade)}
                    maxLength="100"
                    autoComplete="address-level2"
                    required
                  />
                  {errosCampos.cidade && <span className="field-error">{errosCampos.cidade}</span>}
                </label>

                <label>
                  Estado
                  <input
                    name="estado"
                    value={formulario.estado}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.estado)}
                    minLength="2"
                    maxLength="2"
                    autoComplete="address-level1"
                    required
                  />
                  {errosCampos.estado && <span className="field-error">{errosCampos.estado}</span>}
                </label>

                <label>
                  Capacidade máxima
                  <input
                    name="capacidadeMaxima"
                    type="number"
                    value={formulario.capacidadeMaxima}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.capacidadeMaxima)}
                    min="1"
                    step="1"
                    required
                  />
                  {errosCampos.capacidadeMaxima && <span className="field-error">{errosCampos.capacidadeMaxima}</span>}
                </label>

                <label>
                  Valor da diária por animal
                  <input
                    name="valorDiaria"
                    type="number"
                    value={formulario.valorDiaria}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.valorDiaria)}
                    min="0.01"
                    max="99999999.99"
                    step="0.01"
                    required
                  />
                  {errosCampos.valorDiaria && <span className="field-error">{errosCampos.valorDiaria}</span>}
                </label>
              </div>

              <label>
                Descrição
                <textarea
                  name="descricao"
                  value={formulario.descricao}
                  onChange={atualizarCampo}
                  aria-invalid={Boolean(errosCampos.descricao)}
                  maxLength="2000"
                  rows="4"
                  required
                />
                {errosCampos.descricao && <span className="field-error">{errosCampos.descricao}</span>}
              </label>

              <fieldset className="listing-species" aria-invalid={Boolean(errosCampos.idEspecies)}>
                <legend>Espécies aceitas</legend>
                <div>
                  {especies.map((especie) => (
                    <label key={especie.id}>
                      <input
                        type="checkbox"
                        value={especie.id}
                        checked={formulario.idEspecies.includes(String(especie.id))}
                        onChange={alternarEspecie}
                      />
                      <span>{especie.nome}</span>
                    </label>
                  ))}
                </div>
                {errosCampos.idEspecies && <span className="field-error">{errosCampos.idEspecies}</span>}
              </fieldset>

              <div className="listing-form-actions">
                <button type="submit" disabled={salvando || especies.length === 0}>
                  {salvando ? 'Salvando...' : selecionado ? 'Salvar alterações' : 'Cadastrar anúncio'}
                </button>
                {selecionado && <button type="button" onClick={iniciarCadastro}>Cancelar edição</button>}
              </div>
            </form>

      {selecionado && (
        <section className="listing-photos" aria-labelledby="listing-photos-title">
          <div className="listing-photos-heading">
            <div>
              <h4 id="listing-photos-title">Fotografias</h4>
              <p>Até cinco imagens JPEG ou PNG, com no máximo 1 MB cada.</p>
            </div>
            <span>{selecionado.fotos.length}/5</span>
          </div>

          {selecionado.fotos.length > 0 && (
            <div className="listing-photo-grid">
              {selecionado.fotos.map((foto) => (
                <figure key={foto.id}>
                  <img
                    src={foto.urlConteudo}
                    alt={foto.descricaoAlternativa || `Fotografia ${foto.ordem} do anúncio`}
                  />
                  <figcaption>
                    <span>{foto.descricaoAlternativa || `Fotografia ${foto.ordem}`}</span>
                    <button
                      type="button"
                      onClick={() => removerFoto(foto)}
                      disabled={removendoFoto !== null}
                    >
                      {removendoFoto === foto.id ? 'Removendo...' : 'Remover'}
                    </button>
                  </figcaption>
                </figure>
              ))}
            </div>
          )}

          {selecionado.fotos.length < 5 && (
            <div className="listing-photo-upload">
              <label>
                Arquivo
                <input
                  ref={campoArquivoRef}
                  type="file"
                  accept="image/jpeg,image/png"
                  onChange={(evento) => setArquivoFoto(evento.target.files?.[0] ?? null)}
                />
              </label>
              <label>
                Descrição acessível da imagem
                <input
                  value={descricaoFoto}
                  onChange={(evento) => setDescricaoFoto(evento.target.value)}
                  maxLength="160"
                  placeholder="Ex.: quintal cercado com área sombreada"
                />
              </label>
              <button
                type="button"
                onClick={enviarFoto}
                disabled={!arquivoFoto || enviandoFoto}
              >
                {enviandoFoto ? 'Enviando...' : 'Adicionar fotografia'}
              </button>
            </div>
          )}
        </section>
      )}

            {erro && <p className="admin-message error" role="alert">{erro}</p>}
            {mensagem && <p className="admin-message success" role="status">{mensagem}</p>}
          </div>
        </div>
      </section>
    </div>
  )
}

export default GerenciarAnunciosDialog
