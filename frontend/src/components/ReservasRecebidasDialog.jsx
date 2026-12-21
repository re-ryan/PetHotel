import { useEffect, useState } from 'react'
import {
  ReservaServiceError,
  cancelarReservaRecebida,
  confirmarReservaRecebida,
  listarReservasRecebidas,
  realizarCheckIn,
  realizarCheckOut,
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

function dataLocalAtual() {
  const agora = new Date()
  return new Date(agora.getTime() - agora.getTimezoneOffset() * 60_000)
    .toISOString()
    .slice(0, 10)
}

function formatarData(dataIso) {
  return FORMATADOR_DATA.format(new Date(`${dataIso}T00:00:00Z`))
}

function ReservasRecebidasDialog({ onFechar }) {
  const [reservas, setReservas] = useState([])
  const [carregando, setCarregando] = useState(true)
  const [alterando, setAlterando] = useState(null)
  const [confirmandoCancelamento, setConfirmandoCancelamento] = useState(null)
  const [erro, setErro] = useState('')
  const [mensagem, setMensagem] = useState('')
  const [hoje] = useState(dataLocalAtual)

  useEffect(() => {
    const controller = new AbortController()
    const overflowAnterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    listarReservasRecebidas({ signal: controller.signal })
      .then(setReservas)
      .catch((falha) => {
        if (falha?.name !== 'AbortError') {
          setErro(falha instanceof ReservaServiceError
            ? falha.message
            : 'Não foi possível carregar as reservas recebidas.')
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

  const substituir = (reserva) => {
    setReservas((atuais) => atuais.map((item) => (
      item.id === reserva.id ? reserva : item
    )))
  }

  const executar = async (reserva, acao, mensagemSucesso) => {
    setAlterando(reserva.id)
    setErro('')
    setMensagem('')
    try {
      const atualizada = await acao(reserva.id)
      substituir(atualizada)
      setConfirmandoCancelamento(null)
      setMensagem(mensagemSucesso)
    } catch (falha) {
      setErro(falha instanceof ReservaServiceError
        ? falha.message
        : 'Não foi possível atualizar a reserva.')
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
        className="reservations-dialog host-reservations-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="received-reservations-title"
      >
        <header className="reservations-heading">
          <div>
            <span className="eyebrow">Área do anfitrião</span>
            <h2 id="received-reservations-title">Reservas recebidas</h2>
            <p>Confirme solicitações e acompanhe a entrada e a saída dos animais.</p>
          </div>
          <button type="button" aria-label="Fechar reservas recebidas" onClick={onFechar}>×</button>
        </header>

        <div className="reservations-content">
          {carregando && <p className="reservations-feedback">Carregando reservas...</p>}
          {erro && <p className="reservations-message error" role="alert">{erro}</p>}
          {mensagem && <p className="reservations-message success" role="status">{mensagem}</p>}
          {!carregando && !erro && reservas.length === 0 && (
            <div className="reservations-empty">
              <span>Nenhuma solicitação recebida</span>
              <h3>As reservas dos seus anúncios aparecerão aqui.</h3>
              <p>Somente você pode consultar e gerenciar esta operação.</p>
            </div>
          )}

          <div className="reservations-list">
            {reservas.map((reserva) => {
              const podeRealizarCheckIn = hoje >= reserva.dataEntrada && hoje < reserva.dataSaida
              return (
                <article className="reservation-card" key={reserva.id}>
                  <div className="reservation-card-heading">
                    <div>
                      <span>Reserva #{reserva.id}</span>
                      <h3>{reserva.nomeAnuncio}</h3>
                      <p>Tutor: {reserva.nomeTutor}</p>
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
                    <span>Valor total da reserva</span>
                    <strong>{FORMATADOR_MOEDA.format(reserva.valorTotal)}</strong>
                  </div>

                  {['PENDENTE', 'CONFIRMADA', 'EM_ANDAMENTO'].includes(reserva.status) && (
                    <div className="reservation-card-actions host-reservation-actions">
                      {confirmandoCancelamento === reserva.id ? (
                        <div className="reservation-cancel-confirmation">
                          <p>
                            {reserva.status === 'PENDENTE'
                              ? 'Recusar esta solicitação e liberar a vaga?'
                              : 'Cancelar esta reserva confirmada e liberar a vaga?'}
                          </p>
                          <div>
                            <button
                              type="button"
                              onClick={() => executar(
                                reserva,
                                cancelarReservaRecebida,
                                `A reserva #${reserva.id} foi cancelada.`,
                              )}
                              disabled={alterando === reserva.id}
                            >
                              {alterando === reserva.id ? 'Salvando...' : 'Confirmar cancelamento'}
                            </button>
                            <button
                              type="button"
                              onClick={() => setConfirmandoCancelamento(null)}
                              disabled={alterando === reserva.id}
                            >
                              Voltar
                            </button>
                          </div>
                        </div>
                      ) : (
                        <>
                          {reserva.status === 'PENDENTE' && (
                            <button
                              type="button"
                              onClick={() => executar(
                                reserva,
                                confirmarReservaRecebida,
                                `A reserva #${reserva.id} foi confirmada.`,
                              )}
                              disabled={alterando === reserva.id}
                            >
                              {alterando === reserva.id ? 'Salvando...' : 'Confirmar reserva'}
                            </button>
                          )}
                          {reserva.status === 'CONFIRMADA' && (
                            <button
                              type="button"
                              onClick={() => executar(
                                reserva,
                                realizarCheckIn,
                                `Check-in da reserva #${reserva.id} realizado.`,
                              )}
                              disabled={alterando === reserva.id || !podeRealizarCheckIn}
                              title={podeRealizarCheckIn
                                ? 'Registrar a entrada dos animais'
                                : `Disponível de ${formatarData(reserva.dataEntrada)} até antes da saída`}
                            >
                              {alterando === reserva.id ? 'Salvando...' : 'Realizar check-in'}
                            </button>
                          )}
                          {reserva.status === 'EM_ANDAMENTO' && (
                            <button
                              type="button"
                              onClick={() => executar(
                                reserva,
                                realizarCheckOut,
                                `Check-out da reserva #${reserva.id} realizado.`,
                              )}
                              disabled={alterando === reserva.id}
                            >
                              {alterando === reserva.id ? 'Salvando...' : 'Realizar check-out'}
                            </button>
                          )}
                          {['PENDENTE', 'CONFIRMADA'].includes(reserva.status) && (
                            <button
                              type="button"
                              onClick={() => {
                                setConfirmandoCancelamento(reserva.id)
                                setErro('')
                                setMensagem('')
                              }}
                              disabled={alterando === reserva.id}
                            >
                              {reserva.status === 'PENDENTE' ? 'Recusar solicitação' : 'Cancelar reserva'}
                            </button>
                          )}
                        </>
                      )}
                    </div>
                  )}
                </article>
              )
            })}
          </div>
        </div>
      </section>
    </div>
  )
}

export default ReservasRecebidasDialog
