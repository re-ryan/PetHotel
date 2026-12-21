import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_RESERVAS = '/api/reservas'
const ENDPOINT_RESERVAS_RECEBIDAS = '/api/reservas-recebidas'
const STATUS_RESERVA = new Set([
  'PENDENTE',
  'CONFIRMADA',
  'EM_ANDAMENTO',
  'FINALIZADA',
  'CANCELADA',
])
const DATA_ISO = /^\d{4}-\d{2}-\d{2}$/

export { ApiError as ReservaServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_RESERVA }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

function identificadorValido(id) {
  return Number.isInteger(id) && id > 0
}

function animalDaReservaValido(animal) {
  return Boolean(
    animal
    && typeof animal === 'object'
    && identificadorValido(animal.idAnimal)
    && possuiTexto(animal.nome)
    && possuiTexto(animal.especie)
    && typeof animal.valorDiaria === 'number'
    && Number.isFinite(animal.valorDiaria)
    && animal.valorDiaria > 0,
  )
}

function instanteOuNulo(valor) {
  return valor === null || possuiTexto(valor)
}

function historicoDaReservaValido(reserva) {
  if (!instanteOuNulo(reserva.checkInEm) || !instanteOuNulo(reserva.checkOutEm)) return false
  if (reserva.status === 'EM_ANDAMENTO') {
    return possuiTexto(reserva.checkInEm) && reserva.checkOutEm === null
  }
  if (reserva.status === 'FINALIZADA') {
    return possuiTexto(reserva.checkInEm) && possuiTexto(reserva.checkOutEm)
  }
  return reserva.checkInEm === null && reserva.checkOutEm === null
}

function dadosComunsValidos(reserva) {
  return Boolean(
    reserva
    && typeof reserva === 'object'
    && identificadorValido(reserva.id)
    && identificadorValido(reserva.idAnuncio)
    && possuiTexto(reserva.nomeAnuncio)
    && DATA_ISO.test(reserva.dataEntrada)
    && DATA_ISO.test(reserva.dataSaida)
    && Number.isInteger(reserva.quantidadeDiarias)
    && reserva.quantidadeDiarias > 0
    && STATUS_RESERVA.has(reserva.status)
    && historicoDaReservaValido(reserva)
    && typeof reserva.valorTotal === 'number'
    && Number.isFinite(reserva.valorTotal)
    && reserva.valorTotal > 0
    && Array.isArray(reserva.animais)
    && reserva.animais.length > 0
    && reserva.animais.every(animalDaReservaValido)
    && possuiTexto(reserva.criadoEm)
  )
}

export function reservaValida(reserva) {
  return Boolean(
    dadosComunsValidos(reserva)
    && possuiTexto(reserva.nomeAnfitriao)
    && possuiTexto(reserva.cidade)
    && /^[A-Z]{2}$/.test(reserva.estado)
  )
}

export function reservaRecebidaValida(reserva) {
  return Boolean(dadosComunsValidos(reserva) && possuiTexto(reserva.nomeTutor))
}

function validarReserva(reserva, mensagem, idEsperado = null) {
  if (!reservaValida(reserva) || (idEsperado !== null && reserva.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return reserva
}

function validarReservaRecebida(reserva, mensagem, idEsperado = null) {
  if (!reservaRecebidaValida(reserva) || (idEsperado !== null && reserva.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return reserva
}

function validarId(id, recurso) {
  if (!identificadorValido(id)) {
    throw new TypeError(`O identificador ${recurso} deve ser um número inteiro positivo.`)
  }
}

function validarSolicitacao(idAnuncio, dataEntrada, dataSaida, idsAnimais) {
  if (!identificadorValido(idAnuncio)) {
    throw new TypeError('O identificador do anúncio deve ser um número inteiro positivo.')
  }
  if (!DATA_ISO.test(dataEntrada) || !DATA_ISO.test(dataSaida)) {
    throw new TypeError('Informe as datas de entrada e saída.')
  }
  if (dataSaida <= dataEntrada) {
    throw new TypeError('A data de saída deve ser posterior à data de entrada.')
  }
  if (!Array.isArray(idsAnimais) || idsAnimais.length === 0) {
    throw new TypeError('Selecione ao menos um animal.')
  }
  const idsNormalizados = [...new Set(idsAnimais.map(Number))]
  if (idsNormalizados.some((id) => !identificadorValido(id))) {
    throw new TypeError('Os animais selecionados devem possuir identificadores válidos.')
  }
  return idsNormalizados
}

export async function listarReservas({ fetchImpl = globalThis.fetch, signal } = {}) {
  const reservas = await requisicaoApi(ENDPOINT_RESERVAS, { fetchImpl, signal })
  if (!Array.isArray(reservas) || reservas.some((reserva) => !reservaValida(reserva))) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou as reservas em formato inesperado.',
    )
  }
  return reservas
}

export async function buscarReserva(
  id,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id, 'da reserva')
  const reserva = await requisicaoApi(`${ENDPOINT_RESERVAS}/${id}`, { fetchImpl, signal })
  return validarReserva(reserva, 'A API retornou a reserva em formato inesperado.', id)
}

export async function solicitarReserva(
  idAnuncio,
  dataEntrada,
  dataSaida,
  idsAnimais,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  const idsNormalizados = validarSolicitacao(idAnuncio, dataEntrada, dataSaida, idsAnimais)
  const reserva = await requisicaoApi(ENDPOINT_RESERVAS, {
    fetchImpl,
    signal,
    method: 'POST',
    body: {
      idAnuncio,
      dataEntrada,
      dataSaida,
      idsAnimais: idsNormalizados,
    },
    protegerComCsrf: true,
  })
  return validarReserva(reserva, 'A API retornou a reserva criada em formato inesperado.')
}

export async function listarReservasRecebidas({ fetchImpl = globalThis.fetch, signal } = {}) {
  const reservas = await requisicaoApi(ENDPOINT_RESERVAS_RECEBIDAS, { fetchImpl, signal })
  if (!Array.isArray(reservas) || reservas.some((reserva) => !reservaRecebidaValida(reserva))) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou as reservas recebidas em formato inesperado.',
    )
  }
  return reservas
}

export async function buscarReservaRecebida(
  id,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id, 'da reserva')
  const reserva = await requisicaoApi(`${ENDPOINT_RESERVAS_RECEBIDAS}/${id}`, {
    fetchImpl,
    signal,
  })
  return validarReservaRecebida(
    reserva,
    'A API retornou a reserva recebida em formato inesperado.',
    id,
  )
}

async function alterarSituacao(
  endpoint,
  id,
  { fetchImpl = globalThis.fetch, signal } = {},
  recebida = false,
) {
  validarId(id, 'da reserva')
  const reserva = await requisicaoApi(`${endpoint}`, {
    fetchImpl,
    signal,
    method: 'PUT',
    protegerComCsrf: true,
  })
  return recebida
    ? validarReservaRecebida(reserva, 'A API retornou a reserva recebida em formato inesperado.', id)
    : validarReserva(reserva, 'A API retornou a reserva em formato inesperado.', id)
}

export function cancelarReservaDoTutor(id, opcoes = {}) {
  return alterarSituacao(`${ENDPOINT_RESERVAS}/${id}/cancelamento`, id, opcoes)
}

export function confirmarReservaRecebida(id, opcoes = {}) {
  return alterarSituacao(`${ENDPOINT_RESERVAS_RECEBIDAS}/${id}/confirmacao`, id, opcoes, true)
}

export function cancelarReservaRecebida(id, opcoes = {}) {
  return alterarSituacao(`${ENDPOINT_RESERVAS_RECEBIDAS}/${id}/cancelamento`, id, opcoes, true)
}

export function realizarCheckIn(id, opcoes = {}) {
  return alterarSituacao(`${ENDPOINT_RESERVAS_RECEBIDAS}/${id}/check-in`, id, opcoes, true)
}

export function realizarCheckOut(id, opcoes = {}) {
  return alterarSituacao(`${ENDPOINT_RESERVAS_RECEBIDAS}/${id}/check-out`, id, opcoes, true)
}
