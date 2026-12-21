import { useEffect, useState } from 'react'
import {
  ReservaServiceError,
  cancelarReservaDoTutor,
  listarReservas,
} from '../services/reservaService.js'

const FORMATADOR_MOEDA = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
})

const FORMATADOR_DATA = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: 'short',
  year: 'numeric',
  timeZone: 'UTC',
})

const ROTULOS_STATUS = {
  PENDENTE: 'Pendente',
  CONFIRMADA: 'Confirmada',
  EM_ANDAMENTO: 'Em andamento',
  FINALIZADA: 'Finalizada',
  CANCELADA: 'Cancelada',
}

function formatarData(dataIso) {
  return FORMATADOR_DATA.format(new Date(`${dataIso}T00:00:00Z`))
}

function MinhasReservasDialog({ onFechar }) {
  const [reservas, setReservas] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [alterando, setAlterando] = useState(null)
  const [confirmandoCancelamento, setConfirmandoCancelamento] = useState(null)
  const [erro, setErro] = useState('')
  const [mensagem, setMensagem] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    const overflowAnterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    listarReservas({ signal: controller.signal })
      .then(setReservas)
      .catch((falha) => {
        if (falha?.name !== 'AbortError') {
          setErro(falha instanceof ReservaServiceError
            ? falha.message
            : 'Não foi possível carregar suas reservas.')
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

  const cancelar = async (reserva) => {
    setAlterando(reserva.id)
    setErro('')
    setMensagem('')
    try {
      const atualizada = await cancelarReservaDoTutor(reserva.id)
      setReservas((atuais) => atuais.map((item) => (
        item.id === atualizada.id ? atualizada : item
      )))
      setConfirmandoCancelamento(null)
      setMensagem(`A reserva #${reserva.id} foi cancelada.`)
    } catch (falha) {
      setErro(falha instanceof ReservaServiceError
        ? falha.message
        : 'Não foi possível cancelar a reserva.')
    } finally {
      setAlterando(null)
    }
  }

  return (
    <div
      className="reservations-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="reservations-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="reservations-title"
      >
        <header className="reservations-heading">
          <div>
            <span className="eyebrow">Área do tutor</span>
            <h2 id="reservations-title">Minhas reservas</h2>
            <p>Acompanhe as solicitações enviadas aos anfitriões.</p>
          </div>
          <button type="button" aria-label="Fechar minhas reservas" onClick={onFechar}>×</button>
        </header>

        <div className="reservations-content">
          {carregando && <p className="reservations-feedback">Carregando reservas...</p>}
          {erro && <p className="reservations-feedback error" role="alert">{erro}</p>}
          {mensagem && <p className="reservations-message success" role="status">{mensagem}</p>}
          {!carregando && !erro && reservas.length === 0 && (
            <div className="reservations-empty">
              <span>Sem solicitações por enquanto</span>
              <h3>Sua primeira reserva aparecerá aqui.</h3>
              <p>Explore os anúncios, escolha o período e selecione os animais.</p>
            </div>
          )}

          <div className="reservations-list">
            {reservas.map((reserva) => (
              <article className="reservation-card" key={reserva.id}>
                <div className="reservation-card-heading">
                  <div>
                    <span>Reserva #{reserva.id}</span>
                    <h3>{reserva.nomeAnuncio}</h3>
                    <p>{reserva.nomeAnfitriao} · {reserva.cidade}/{reserva.estado}</p>
                  </div>
                  <span className={`reservation-status ${reserva.status.toLowerCase()}`}>
                    {ROTULOS_STATUS[reserva.status]}
                  </span>
                </div>

                <div className="reservation-period">
                  <div><span>Entrada</span><strong>{formatarData(reserva.dataEntrada)}</strong></div>
                  <div><span>Saída</span><strong>{formatarData(reserva.dataSaida)}</strong></div>
                  <div><span>Período</span><strong>{reserva.quantidadeDiarias} {reserva.quantidadeDiarias === 1 ? 'diária' : 'diárias'}</strong></div>
                </div>

                <div className="reservation-pet-list">
                  {reserva.animais.map((animal) => (
                    <div key={animal.idAnimal}>
                      <span><strong>{animal.nome}</strong><small>{animal.especie}</small></span>
                      <span>{FORMATADOR_MOEDA.format(animal.valorDiaria)} / dia</span>
                    </div>
                  ))}
                </div>

                <div className="reservation-total">
                  <span>Valor total da solicitação</span>
                  <strong>{FORMATADOR_MOEDA.format(reserva.valorTotal)}</strong>
                </div>
                {['PENDENTE', 'CONFIRMADA'].includes(reserva.status) && (
                  <div className="reservation-card-actions">
                    {confirmandoCancelamento === reserva.id ? (
                      <div className="reservation-cancel-confirmation">
                        <p>Cancelar esta reserva e liberar a vaga para o período?</p>
                        <div>
                          <button
                            type="button"
                            onClick={() => cancelar(reserva)}
                            disabled={alterando === reserva.id}
                          >
                            {alterando === reserva.id ? 'Cancelando...' : 'Confirmar cancelamento'}
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmandoCancelamento(null)}
                            disabled={alterando === reserva.id}
                          >
                            Manter reserva
                          </button>
                        </div>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => {
                          setConfirmandoCancelamento(reserva.id)
                          setErro('')
                          setMensagem('')
                        }}
                      >
                        Cancelar reserva
                      </button>
                    )}
                  </div>
                )}
              </article>
            ))}
          </div>
        </div>
      </section>
    </div>
  )
}

export default MinhasReservasDialog
