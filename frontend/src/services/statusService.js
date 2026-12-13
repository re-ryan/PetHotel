import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_STATUS = '/api/status'

export { ApiError as StatusServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_STATUS }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

export function statusValido(dados) {
  return Boolean(
    dados
    && typeof dados === 'object'
    && possuiTexto(dados.aplicacao)
    && dados.status === 'online'
    && possuiTexto(dados.mensagem),
  )
}

export async function consultarStatus({ fetchImpl = globalThis.fetch, signal } = {}) {
  const dados = await requisicaoApi(ENDPOINT_STATUS, { fetchImpl, signal })
  if (!statusValido(dados)) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'O backend retornou dados em formato inesperado.',
    )
  }
  return dados
}
