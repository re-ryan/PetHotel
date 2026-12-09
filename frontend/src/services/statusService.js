const ENDPOINT_STATUS = '/api/status'

export const CODIGOS_ERRO_STATUS = Object.freeze({
  HTTP: 'http',
  REDE: 'rede',
  RESPOSTA_INVALIDA: 'resposta-invalida',
})

export class StatusServiceError extends Error {
  constructor(codigo, mensagem, { statusHttp = null, causa } = {}) {
    super(mensagem, causa ? { cause: causa } : undefined)
    this.name = 'StatusServiceError'
    this.codigo = codigo
    this.statusHttp = statusHttp
  }
}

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
  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  let resposta

  try {
    resposta = await fetchImpl(ENDPOINT_STATUS, {
      method: 'GET',
      headers: { Accept: 'application/json' },
      signal,
    })
  } catch (erro) {
    if (erro?.name === 'AbortError') {
      throw erro
    }

    throw new StatusServiceError(
      CODIGOS_ERRO_STATUS.REDE,
      'Não foi possível conectar ao backend.',
      { causa: erro },
    )
  }

  if (!resposta.ok) {
    throw new StatusServiceError(
      CODIGOS_ERRO_STATUS.HTTP,
      `O backend respondeu com o status ${resposta.status}.`,
      { statusHttp: resposta.status },
    )
  }

  let dados

  try {
    dados = await resposta.json()
  } catch (erro) {
    throw new StatusServiceError(
      CODIGOS_ERRO_STATUS.RESPOSTA_INVALIDA,
      'O backend retornou uma resposta que não pôde ser lida.',
      { causa: erro },
    )
  }

  if (!statusValido(dados)) {
    throw new StatusServiceError(
      CODIGOS_ERRO_STATUS.RESPOSTA_INVALIDA,
      'O backend retornou dados em formato inesperado.',
    )
  }

  return dados
}
