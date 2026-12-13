import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_ESPECIES = '/api/especies'

export { ApiError as EspecieServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_ESPECIE }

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
  const especies = await requisicaoApi(ENDPOINT_ESPECIES, { fetchImpl, signal })
  if (!Array.isArray(especies) || !especies.every(especieValida)) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou espécies em formato inesperado.',
    )
  }
  return especies
}
