import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_ANUNCIOS = '/api/anuncios'
const TIPOS_SERVICO = new Set(['HOTEL', 'CRECHE', 'PET_SITTING'])

export { ApiError as AnuncioServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_ANUNCIO }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

function especieAceitaValida(especie) {
  return Boolean(
    especie
    && typeof especie === 'object'
    && Number.isInteger(especie.id)
    && possuiTexto(especie.nome),
  )
}

export function anuncioValido(anuncio) {
  return Boolean(
    anuncio
    && typeof anuncio === 'object'
    && Number.isInteger(anuncio.id)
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
    && typeof anuncio.ativo === 'boolean'
    && Array.isArray(anuncio.especiesAceitas)
    && anuncio.especiesAceitas.length > 0
    && anuncio.especiesAceitas.every(especieAceitaValida)
    && possuiTexto(anuncio.criadoEm)
    && possuiTexto(anuncio.atualizadoEm),
  )
}

function validarId(id) {
  if (!Number.isInteger(id) || id <= 0) {
    throw new TypeError('O identificador do anúncio deve ser um número inteiro positivo.')
  }
}

function validarAnuncio(anuncio, mensagem, idEsperado = null) {
  if (!anuncioValido(anuncio) || (idEsperado !== null && anuncio.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return anuncio
}

function normalizarDados(dados) {
  return {
    nome: dados.nome,
    descricao: dados.descricao,
    tipoServico: dados.tipoServico,
    cidade: dados.cidade,
    estado: dados.estado,
    capacidadeMaxima: Number(dados.capacidadeMaxima),
    valorDiaria: Number(dados.valorDiaria),
    idEspecies: [...new Set(dados.idEspecies.map(Number))],
  }
}

export async function listarAnuncios({ fetchImpl = globalThis.fetch, signal } = {}) {
  const anuncios = await requisicaoApi(ENDPOINT_ANUNCIOS, { fetchImpl, signal })
  if (!Array.isArray(anuncios) || anuncios.some((anuncio) => !anuncioValido(anuncio))) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou os anúncios em formato inesperado.',
    )
  }
  return anuncios
}

export async function cadastrarAnuncio(dados, { fetchImpl = globalThis.fetch, signal } = {}) {
  const anuncio = await requisicaoApi(ENDPOINT_ANUNCIOS, {
    fetchImpl,
    signal,
    method: 'POST',
    body: normalizarDados(dados),
    protegerComCsrf: true,
  })
  return validarAnuncio(anuncio, 'A API retornou o anúncio criado em formato inesperado.')
}

export async function atualizarAnuncio(
  id,
  dados,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  const anuncio = await requisicaoApi(`${ENDPOINT_ANUNCIOS}/${id}`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: normalizarDados(dados),
    protegerComCsrf: true,
  })
  return validarAnuncio(anuncio, 'A API retornou o anúncio atualizado em formato inesperado.', id)
}

export async function alterarDisponibilidadeAnuncio(
  id,
  disponivel,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  if (typeof disponivel !== 'boolean') {
    throw new TypeError('A disponibilidade do anúncio deve ser verdadeira ou falsa.')
  }
  const anuncio = await requisicaoApi(`${ENDPOINT_ANUNCIOS}/${id}/disponibilidade`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: { disponivel },
    protegerComCsrf: true,
  })
  return validarAnuncio(anuncio, 'A API retornou a disponibilidade em formato inesperado.', id)
}

export async function alterarAtivacaoAnuncio(
  id,
  ativo,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  if (typeof ativo !== 'boolean') {
    throw new TypeError('A situação do anúncio deve ser verdadeira ou falsa.')
  }
  const anuncio = await requisicaoApi(`${ENDPOINT_ANUNCIOS}/${id}/ativacao`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: { ativo },
    protegerComCsrf: true,
  })
  return validarAnuncio(anuncio, 'A API retornou a situação do anúncio em formato inesperado.', id)
}
