import { useEffect, useRef, useState } from 'react'
import {
  AnimalServiceError,
  alterarAtivacaoAnimal,
  atualizarAnimal,
  cadastrarAnimal,
  listarAnimais,
} from '../services/animalService.js'
import { listarEspecies } from '../services/especieService.js'

const FORMULARIO_INICIAL = {
  idEspecie: '',
  nome: '',
  raca: '',
  dataNascimento: '',
  pesoKg: '',
  restricoesAlimentares: '',
  necessidadesEspeciais: '',
  medicamentos: '',
  instrucoesCuidado: '',
  observacoes: '',
}

function ordenarAnimais(animais) {
  return [...animais].sort((a, b) => (
    Number(b.ativo) - Number(a.ativo)
    || a.nome.localeCompare(b.nome, 'pt-BR')
    || a.id - b.id
  ))
}

function formularioDoAnimal(animal) {
  return {
    idEspecie: String(animal.idEspecie),
    nome: animal.nome,
    raca: animal.raca ?? '',
    dataNascimento: animal.dataNascimento ?? '',
    pesoKg: animal.pesoKg === null ? '' : String(animal.pesoKg),
    restricoesAlimentares: animal.restricoesAlimentares ?? '',
    necessidadesEspeciais: animal.necessidadesEspeciais ?? '',
    medicamentos: animal.medicamentos ?? '',
    instrucoesCuidado: animal.instrucoesCuidado ?? '',
    observacoes: animal.observacoes ?? '',
  }
}

function obterDataLocalAtual() {
  const agora = new Date()
  return new Date(agora.getTime() - agora.getTimezoneOffset() * 60_000)
    .toISOString()
    .slice(0, 10)
}

function GerenciarAnimaisDialog({ onFechar }) {
  const [animais, setAnimais] = useState([])
  const [especies, setEspecies] = useState([])
  const [selecionado, setSelecionado] = useState(null)
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const [carregando, setCarregando] = useState(true)
  const [salvando, setSalvando] = useState(false)
  const [alterandoAtivacao, setAlterandoAtivacao] = useState(null)
  const [erro, setErro] = useState('')
  const [errosCampos, setErrosCampos] = useState({})
  const [mensagem, setMensagem] = useState('')
  const [dataMaxima] = useState(obterDataLocalAtual)
  const campoNomeRef = useRef(null)

  useEffect(() => {
    const controller = new AbortController()
    const overflowAnterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    Promise.all([
      listarAnimais({ signal: controller.signal }),
      listarEspecies({ signal: controller.signal }),
    ])
      .then(([animaisRecebidos, especiesRecebidas]) => {
        setAnimais(ordenarAnimais(animaisRecebidos))
        setEspecies(especiesRecebidas)
        setFormulario((atual) => ({
          ...atual,
          idEspecie: atual.idEspecie || String(especiesRecebidas[0]?.id ?? ''),
        }))
      })
      .catch((falha) => {
        if (falha?.name !== 'AbortError') {
          setErro(falha instanceof AnimalServiceError
            ? falha.message
            : 'Não foi possível carregar seus animais.')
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
    setFormulario({
      ...FORMULARIO_INICIAL,
      idEspecie: String(especies[0]?.id ?? ''),
    })
    limparMensagens()
    window.requestAnimationFrame(() => campoNomeRef.current?.focus())
  }

  const iniciarEdicao = (animal) => {
    setSelecionado(animal)
    setFormulario(formularioDoAnimal(animal))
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

  const substituirNaLista = (animal) => {
    setAnimais((atuais) => ordenarAnimais([
      ...atuais.filter((item) => item.id !== animal.id),
      animal,
    ]))
  }

  const salvar = async (evento) => {
    evento.preventDefault()
    setSalvando(true)
    limparMensagens()

    try {
      const animal = selecionado
        ? await atualizarAnimal(selecionado.id, formulario)
        : await cadastrarAnimal(formulario)
      substituirNaLista(animal)
      setSelecionado(animal)
      setFormulario(formularioDoAnimal(animal))
      setMensagem(selecionado
        ? 'Dados do animal atualizados.'
        : `${animal.nome}: cadastro realizado com sucesso.`)
    } catch (falha) {
      if (falha instanceof AnimalServiceError) {
        setErro(falha.message)
        setErrosCampos(falha.campos)
      } else {
        setErro('Não foi possível salvar o animal.')
      }
    } finally {
      setSalvando(false)
    }
  }

  const alterarAtivacao = async (animal) => {
    setAlterandoAtivacao(animal.id)
    limparMensagens()

    try {
      const atualizado = await alterarAtivacaoAnimal(animal.id, !animal.ativo)
      substituirNaLista(atualizado)
      if (selecionado?.id === atualizado.id) {
        setSelecionado(atualizado)
        setFormulario(formularioDoAnimal(atualizado))
      }
      setMensagem(atualizado.ativo
        ? `${atualizado.nome} voltou a ficar disponível para reservas.`
        : `O cadastro de ${atualizado.nome} foi inativado e permanece no histórico.`)
    } catch (falha) {
      setErro(falha instanceof AnimalServiceError
        ? falha.message
        : 'Não foi possível alterar a situação do animal.')
    } finally {
      setAlterandoAtivacao(null)
    }
  }

  return (
    <div
      className="pets-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="pets-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="pets-title"
      >
        <header className="pets-heading">
          <div>
            <span className="eyebrow">Área do tutor</span>
            <h2 id="pets-title">Meus animais</h2>
            <p>Mantenha as informações que o anfitrião precisará durante a reserva.</p>
          </div>
          <button type="button" aria-label="Fechar meus animais" onClick={onFechar}>×</button>
        </header>

        <div className="pets-content">
          <aside className="pets-list-panel" aria-label="Animais cadastrados">
            <div className="pets-list-heading">
              <div><strong>Animais</strong><span>{animais.length} cadastrados</span></div>
              <button type="button" onClick={iniciarCadastro}>Novo animal</button>
            </div>

            {carregando && <p className="pets-empty">Carregando seus animais...</p>}
            {!carregando && animais.length === 0 && (
              <p className="pets-empty">Você ainda não cadastrou nenhum animal.</p>
            )}

            <div className="pets-list">
              {animais.map((animal) => (
                <article
                  className={`pet-list-item ${selecionado?.id === animal.id ? 'selected' : ''}`}
                  key={animal.id}
                >
                  <button type="button" className="pet-select" onClick={() => iniciarEdicao(animal)}>
                    <span className={`pet-status ${animal.ativo ? 'active' : 'inactive'}`}>
                      {animal.ativo ? 'Ativo' : 'Inativo'}
                    </span>
                    <strong>{animal.nome}</strong>
                    <small>{animal.especie}{animal.raca ? ` · ${animal.raca}` : ''}</small>
                  </button>
                  <button
                    type="button"
                    className="pet-activation"
                    onClick={() => alterarAtivacao(animal)}
                    disabled={alterandoAtivacao === animal.id}
                  >
                    {alterandoAtivacao === animal.id
                      ? 'Salvando...'
                      : animal.ativo ? 'Inativar' : 'Reativar'}
                  </button>
                </article>
              ))}
            </div>
          </aside>

          <div className="pet-form-panel">
            <div className="pet-form-heading">
              <span>{selecionado ? 'Editar animal' : 'Novo animal'}</span>
              <h3>{selecionado?.nome ?? 'Quem fará parte da reserva?'}</h3>
            </div>

            <form className="pet-form" onSubmit={salvar}>
              <div className="pet-form-grid">
                <label>
                  Nome
                  <input
                    ref={campoNomeRef}
                    name="nome"
                    value={formulario.nome}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.nome)}
                    maxLength="100"
                    required
                  />
                  {errosCampos.nome && <span className="field-error">{errosCampos.nome}</span>}
                </label>

                <label>
                  Espécie
                  <select
                    name="idEspecie"
                    value={formulario.idEspecie}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.idEspecie)}
                    required
                  >
                    <option value="" disabled>Selecione</option>
                    {especies.map((especie) => (
                      <option value={especie.id} key={especie.id}>{especie.nome}</option>
                    ))}
                  </select>
                  {errosCampos.idEspecie && <span className="field-error">{errosCampos.idEspecie}</span>}
                </label>

                <label>
                  Raça
                  <input
                    name="raca"
                    value={formulario.raca}
                    onChange={atualizarCampo}
                    maxLength="100"
                  />
                </label>

                <label>
                  Data de nascimento
                  <input
                    name="dataNascimento"
                    type="date"
                    value={formulario.dataNascimento}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.dataNascimento)}
                    max={dataMaxima}
                  />
                  {errosCampos.dataNascimento && <span className="field-error">{errosCampos.dataNascimento}</span>}
                </label>

                <label>
                  Peso em kg
                  <input
                    name="pesoKg"
                    type="number"
                    value={formulario.pesoKg}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.pesoKg)}
                    min="0.01"
                    max="999.99"
                    step="0.01"
                  />
                  {errosCampos.pesoKg && <span className="field-error">{errosCampos.pesoKg}</span>}
                </label>
              </div>

              <div className="pet-care-grid">
                <label>
                  Restrições alimentares
                  <textarea name="restricoesAlimentares" value={formulario.restricoesAlimentares} onChange={atualizarCampo} maxLength="2000" rows="3" />
                </label>
                <label>
                  Necessidades especiais
                  <textarea name="necessidadesEspeciais" value={formulario.necessidadesEspeciais} onChange={atualizarCampo} maxLength="2000" rows="3" />
                </label>
                <label>
                  Medicamentos
                  <textarea name="medicamentos" value={formulario.medicamentos} onChange={atualizarCampo} maxLength="2000" rows="3" />
                </label>
                <label>
                  Instruções de cuidado
                  <textarea name="instrucoesCuidado" value={formulario.instrucoesCuidado} onChange={atualizarCampo} maxLength="2000" rows="3" />
                </label>
              </div>

              <label>
                Observações
                <textarea name="observacoes" value={formulario.observacoes} onChange={atualizarCampo} maxLength="2000" rows="3" />
              </label>

              <div className="pet-form-actions">
                <button type="submit" disabled={salvando || especies.length === 0}>
                  {salvando ? 'Salvando...' : selecionado ? 'Salvar alterações' : 'Cadastrar animal'}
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

export default GerenciarAnimaisDialog
