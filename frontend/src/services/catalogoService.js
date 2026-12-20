import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'
import { fotoAnuncioValida } from './anuncioService.js'

const ENDPOINT_CATALOGO = '/api/catalogo/anuncios'
const TIPOS_SERVICO = new Set(['HOTEL', 'CRECHE', 'PET_SITTING'])

export { ApiError as CatalogoServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_CATALOGO }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

function especieValida(especie) {
  return Boolean(
    especie
    && typeof especie === 'object'
    && Number.isInteger(especie.id)
    && especie.id > 0
    && possuiTexto(especie.nome),
  )
}

export function anuncioCatalogoValido(anuncio) {
  return Boolean(
    anuncio
    && typeof anuncio === 'object'
    && Number.isInteger(anuncio.id)
    && anuncio.id > 0
    && possuiTexto(anuncio.nome)
    && possuiTexto(anuncio.descricao)
    && TIPOS_SERVICO.has(anuncio.tipoServico)
    && possuiTexto(anuncio.cidade)
    && /^[A-Z]{2}$/.test(anuncio.estado)
    && Number.isInteger(anuncio.capacidadeMaxima)
    && anuncio.capacidadeMaxima > 0
    && typeof anuncio.valorDiaria === 'number'
    && Number.isFinite(anuncio.valorDiaria)
    && anuncio.valorDiaria > 0
    && typeof anuncio.disponivel === 'boolean'
    && possuiTexto(anuncio.nomeAnfitriao)
    && Array.isArray(anuncio.especiesAceitas)
    && anuncio.especiesAceitas.length > 0
    && anuncio.especiesAceitas.every(especieValida)
    && Array.isArray(anuncio.fotos)
    && anuncio.fotos.length <= 5
    && anuncio.fotos.every(fotoAnuncioValida),
  )
}

function validarAnuncio(anuncio, mensagem, idEsperado = null) {
  if (!anuncioCatalogoValido(anuncio) || (idEsperado !== null && anuncio.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return anuncio
}

export async function listarCatalogo({ fetchImpl = globalThis.fetch, signal } = {}) {
  const anuncios = await requisicaoApi(ENDPOINT_CATALOGO, { fetchImpl, signal })
  if (!Array.isArray(anuncios) || anuncios.some((anuncio) => !anuncioCatalogoValido(anuncio))) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou o catálogo em formato inesperado.',
    )
  }
  return anuncios
}

export async function buscarAnuncioCatalogo(
  id,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  if (!Number.isInteger(id) || id <= 0) {
    throw new TypeError('O identificador do anúncio deve ser um número inteiro positivo.')
  }
  const anuncio = await requisicaoApi(`${ENDPOINT_CATALOGO}/${id}`, { fetchImpl, signal })
  return validarAnuncio(anuncio, 'A API retornou o anúncio em formato inesperado.', id)
}
