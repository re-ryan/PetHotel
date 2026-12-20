import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_RESERVAS = '/api/reservas'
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

export function reservaValida(reserva) {
  return Boolean(
    reserva
    && typeof reserva === 'object'
    && identificadorValido(reserva.id)
    && identificadorValido(reserva.idAnuncio)
    && possuiTexto(reserva.nomeAnuncio)
    && possuiTexto(reserva.nomeAnfitriao)
    && possuiTexto(reserva.cidade)
    && /^[A-Z]{2}$/.test(reserva.estado)
    && DATA_ISO.test(reserva.dataEntrada)
    && DATA_ISO.test(reserva.dataSaida)
    && Number.isInteger(reserva.quantidadeDiarias)
    && reserva.quantidadeDiarias > 0
    && STATUS_RESERVA.has(reserva.status)
    && typeof reserva.valorTotal === 'number'
    && Number.isFinite(reserva.valorTotal)
    && reserva.valorTotal > 0
    && Array.isArray(reserva.animais)
    && reserva.animais.length > 0
    && reserva.animais.every(animalDaReservaValido)
    && possuiTexto(reserva.criadoEm),
  )
}

function validarReserva(reserva, mensagem, idEsperado = null) {
  if (!reservaValida(reserva) || (idEsperado !== null && reserva.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return reserva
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
  if (!identificadorValido(id)) {
    throw new TypeError('O identificador da reserva deve ser um número inteiro positivo.')
  }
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
