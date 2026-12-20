import { useMemo, useState } from 'react'
import {
  ReservaServiceError,
  solicitarReserva,
} from '../services/reservaService.js'

const FORMATADOR_MOEDA = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
})

const FORMATADOR_DATA = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: 'long',
  year: 'numeric',
  timeZone: 'UTC',
})

function dataLocalAtual() {
  const agora = new Date()
  return new Date(agora.getTime() - agora.getTimezoneOffset() * 60_000)
    .toISOString()
    .slice(0, 10)
}

function adicionarDias(dataIso, quantidade) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(dataIso)) return ''
  const [ano, mes, dia] = dataIso.split('-').map(Number)
  return new Date(Date.UTC(ano, mes - 1, dia + quantidade)).toISOString().slice(0, 10)
}

function quantidadeDiarias(dataEntrada, dataSaida) {
  if (!dataEntrada || !dataSaida || dataSaida <= dataEntrada) return 0
  const [anoEntrada, mesEntrada, diaEntrada] = dataEntrada.split('-').map(Number)
  const [anoSaida, mesSaida, diaSaida] = dataSaida.split('-').map(Number)
  return Math.round((
    Date.UTC(anoSaida, mesSaida - 1, diaSaida)
    - Date.UTC(anoEntrada, mesEntrada - 1, diaEntrada)
  ) / 86_400_000)
}

function formatarData(dataIso) {
  return FORMATADOR_DATA.format(new Date(`${dataIso}T00:00:00Z`))
}

function SolicitarReservaDialog({ anuncio, animais, onFechar, onGerenciarAnimais }) {
  const [dataEntrada, setDataEntrada] = useState('')
  const [dataSaida, setDataSaida] = useState('')
  const [idsAnimais, setIdsAnimais] = useState([])
  const [salvando, setSalvando] = useState(false)
  const [erro, setErro] = useState('')
  const [errosCampos, setErrosCampos] = useState({})
  const [reservaCriada, setReservaCriada] = useState(null)
  const [hoje] = useState(dataLocalAtual)
  const especiesAceitas = useMemo(
    () => new Set(anuncio.especiesAceitas.map((especie) => especie.id)),
    [anuncio.especiesAceitas],
  )
  const animaisAtivos = useMemo(
    () => animais.filter((animal) => animal.ativo),
    [animais],
  )
  const diarias = quantidadeDiarias(dataEntrada, dataSaida)
  const valorEstimado = diarias * idsAnimais.length * anuncio.valorDiaria

  const alternarAnimal = (animal) => {
    if (!especiesAceitas.has(animal.idEspecie)) return
    setIdsAnimais((atuais) => atuais.includes(animal.id)
      ? atuais.filter((id) => id !== animal.id)
      : [...atuais, animal.id])
    setErrosCampos((atuais) => ({ ...atuais, idsAnimais: undefined }))
    setErro('')
  }

  const alterarEntrada = (evento) => {
    const novaEntrada = evento.target.value
    setDataEntrada(novaEntrada)
    if (dataSaida && dataSaida <= novaEntrada) setDataSaida('')
    setErrosCampos((atuais) => ({ ...atuais, dataEntrada: undefined, dataSaida: undefined }))
    setErro('')
  }

  const enviar = async (evento) => {
    evento.preventDefault()
    setSalvando(true)
    setErro('')
    setErrosCampos({})

    try {
      const reserva = await solicitarReserva(
        anuncio.id,
        dataEntrada,
        dataSaida,
        idsAnimais,
      )
      setReservaCriada(reserva)
    } catch (falha) {
      if (falha instanceof ReservaServiceError) {
        setErro(falha.message)
        setErrosCampos(falha.campos)
      } else if (falha instanceof TypeError) {
        setErro(falha.message)
      } else {
        setErro('Não foi possível enviar a solicitação de reserva.')
      }
    } finally {
      setSalvando(false)
    }
  }

  return (
    <div
      className="reservation-request-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="reservation-request-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="reservation-request-title"
      >
        <header className="reservation-request-heading">
          <div>
            <span className="eyebrow">Solicitação de reserva</span>
            <h2 id="reservation-request-title">{anuncio.nome}</h2>
            <p>{anuncio.nomeAnfitriao} · {anuncio.cidade}/{anuncio.estado}</p>
          </div>
          <button type="button" aria-label="Fechar solicitação" onClick={onFechar}>×</button>
        </header>

        {reservaCriada ? (
          <div className="reservation-success" role="status">
            <span className="reservation-status pending">Pendente</span>
            <h3>Solicitação enviada</h3>
            <p>
              A reserva #{reservaCriada.id} foi enviada ao anfitrião e ainda precisa ser confirmada.
            </p>
            <dl>
              <div><dt>Período</dt><dd>{formatarData(reservaCriada.dataEntrada)} a {formatarData(reservaCriada.dataSaida)}</dd></div>
              <div><dt>Animais</dt><dd>{reservaCriada.animais.map((animal) => animal.nome).join(', ')}</dd></div>
              <div><dt>Total</dt><dd>{FORMATADOR_MOEDA.format(reservaCriada.valorTotal)}</dd></div>
            </dl>
            <button type="button" onClick={onFechar}>Voltar ao catálogo</button>
          </div>
        ) : (
          <form className="reservation-request-form" onSubmit={enviar}>
            <div className="reservation-dates">
              <label>
                Entrada
                <input
                  type="date"
                  value={dataEntrada}
                  min={hoje}
                  onChange={alterarEntrada}
                  aria-invalid={Boolean(errosCampos.dataEntrada)}
                  required
                />
                {errosCampos.dataEntrada && <span className="field-error">{errosCampos.dataEntrada}</span>}
              </label>
              <label>
                Saída
                <input
                  type="date"
                  value={dataSaida}
                  min={adicionarDias(dataEntrada || hoje, 1)}
                  onChange={(evento) => {
                    setDataSaida(evento.target.value)
                    setErrosCampos((atuais) => ({ ...atuais, dataSaida: undefined }))
                    setErro('')
                  }}
                  aria-invalid={Boolean(errosCampos.dataSaida)}
                  required
                />
                {errosCampos.dataSaida && <span className="field-error">{errosCampos.dataSaida}</span>}
              </label>
            </div>

            <fieldset className="reservation-pets" aria-invalid={Boolean(errosCampos.idsAnimais)}>
              <legend>Quais animais participarão?</legend>
              {animaisAtivos.length === 0 ? (
                <div className="reservation-no-pets">
                  <p>Cadastre um animal ativo antes de solicitar a reserva.</p>
                  <button type="button" onClick={onGerenciarAnimais}>Gerenciar meus animais</button>
                </div>
              ) : (
                <div className="reservation-pet-options">
                  {animaisAtivos.map((animal) => {
                    const compativel = especiesAceitas.has(animal.idEspecie)
                    return (
                      <label className={compativel ? '' : 'incompatible'} key={animal.id}>
                        <input
                          type="checkbox"
                          checked={idsAnimais.includes(animal.id)}
                          disabled={!compativel}
                          onChange={() => alternarAnimal(animal)}
                        />
                        <span><strong>{animal.nome}</strong><small>{animal.especie}</small></span>
                        {!compativel && <em>Espécie não aceita</em>}
                      </label>
                    )
                  })}
                </div>
              )}
              {errosCampos.idsAnimais && <span className="field-error">{errosCampos.idsAnimais}</span>}
            </fieldset>

            <div className="reservation-estimate">
              <div>
                <span>Diária por animal</span>
                <strong>{FORMATADOR_MOEDA.format(anuncio.valorDiaria)}</strong>
              </div>
              <div>
                <span>Estimativa</span>
                <strong>{FORMATADOR_MOEDA.format(valorEstimado)}</strong>
              </div>
              <p>
                {diarias > 0 && idsAnimais.length > 0
                  ? `${diarias} ${diarias === 1 ? 'diária' : 'diárias'} × ${idsAnimais.length} ${idsAnimais.length === 1 ? 'animal' : 'animais'}`
                  : 'Selecione o período e os animais para calcular.'}
              </p>
            </div>

            {erro && <p className="reservation-message error" role="alert">{erro}</p>}

            <div className="reservation-request-actions">
              <button
                type="submit"
                disabled={salvando || idsAnimais.length === 0 || diarias === 0}
              >
                {salvando ? 'Enviando...' : 'Enviar solicitação'}
              </button>
              <button type="button" onClick={onFechar}>Voltar</button>
            </div>
          </form>
        )}
      </section>
    </div>
  )
}

export default SolicitarReservaDialog
