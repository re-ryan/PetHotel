const ENDPOINT_ESPECIES = '/api/especies'

export const CODIGOS_ERRO_ESPECIE = Object.freeze({
  HTTP: 'http',
  REDE: 'rede',
  RESPOSTA_INVALIDA: 'resposta-invalida',
})

export class EspecieServiceError extends Error {
  constructor(codigo, mensagem, { statusHttp = null, causa } = {}) {
    super(mensagem, causa ? { cause: causa } : undefined)
    this.name = 'EspecieServiceError'
    this.codigo = codigo
    this.statusHttp = statusHttp
  }
}

function especieValida(especie) {
  return Boolean(
    especie
    && typeof especie === 'object'
    && Number.isInteger(especie.id)
    && typeof especie.nome === 'string'
    && especie.nome.trim().length > 0,
  )
}

export async function listarEspecies({ fetchImpl = globalThis.fetch, signal } = {}) {
  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  let resposta

  try {
    resposta = await fetchImpl(ENDPOINT_ESPECIES, {
      method: 'GET',
      headers: { Accept: 'application/json' },
      signal,
    })
  } catch (erro) {
    if (erro?.name === 'AbortError') {
      throw erro
    }

    throw new EspecieServiceError(
      CODIGOS_ERRO_ESPECIE.REDE,
      'Não foi possível consultar as espécies.',
      { causa: erro },
    )
  }

  if (!resposta.ok) {
    throw new EspecieServiceError(
      CODIGOS_ERRO_ESPECIE.HTTP,
      `A API respondeu com o status ${resposta.status}.`,
      { statusHttp: resposta.status },
    )
  }

  let especies

  try {
    especies = await resposta.json()
  } catch (erro) {
    throw new EspecieServiceError(
      CODIGOS_ERRO_ESPECIE.RESPOSTA_INVALIDA,
      'A API retornou uma resposta que não pôde ser lida.',
      { causa: erro },
    )
  }

  if (!Array.isArray(especies) || !especies.every(especieValida)) {
    throw new EspecieServiceError(
      CODIGOS_ERRO_ESPECIE.RESPOSTA_INVALIDA,
      'A API retornou espécies em formato inesperado.',
    )
  }

  return especies
}
