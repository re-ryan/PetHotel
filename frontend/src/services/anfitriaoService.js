import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_ANFITRIOES = '/api/anfitrioes'
const TIPOS_ANFITRIAO = new Set(['HOTEL', 'CRECHE', 'PET_SITTER'])

export { ApiError as AnfitriaoServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_ANFITRIAO }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

export function anfitriaoValido(anfitriao) {
  return Boolean(
    anfitriao
    && typeof anfitriao === 'object'
    && Number.isInteger(anfitriao.id)
    && Number.isInteger(anfitriao.idUsuario)
    && possuiTexto(anfitriao.nome)
    && possuiTexto(anfitriao.email)
    && possuiTexto(anfitriao.nomePublico)
    && TIPOS_ANFITRIAO.has(anfitriao.tipo)
    && possuiTexto(anfitriao.telefone)
    && (anfitriao.descricao === null || typeof anfitriao.descricao === 'string')
    && typeof anfitriao.ativo === 'boolean'
    && possuiTexto(anfitriao.criadoEm)
    && possuiTexto(anfitriao.atualizadoEm),
  )
}

function validarId(id) {
  if (!Number.isInteger(id) || id <= 0) {
    throw new TypeError('O identificador do anfitrião deve ser um número inteiro positivo.')
  }
}

function validarAnfitriao(anfitriao, mensagem, idEsperado = null) {
  if (!anfitriaoValido(anfitriao) || (idEsperado !== null && anfitriao.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return anfitriao
}

function dadosComuns(dados) {
  return {
    nome: dados.nome,
    email: dados.email,
    nomePublico: dados.nomePublico,
    tipo: dados.tipo,
    telefone: dados.telefone,
    descricao: dados.descricao,
  }
}

export async function listarAnfitrioes({ fetchImpl = globalThis.fetch, signal } = {}) {
  const anfitrioes = await requisicaoApi(ENDPOINT_ANFITRIOES, { fetchImpl, signal })
  if (!Array.isArray(anfitrioes) || anfitrioes.some((anfitriao) => !anfitriaoValido(anfitriao))) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou a lista de anfitriões em formato inesperado.',
    )
  }
  return anfitrioes
}

export async function cadastrarAnfitriao(dados, { fetchImpl = globalThis.fetch, signal } = {}) {
  const anfitriao = await requisicaoApi(ENDPOINT_ANFITRIOES, {
    fetchImpl,
    signal,
    method: 'POST',
    body: { ...dadosComuns(dados), senha: dados.senha },
    protegerComCsrf: true,
  })
  return validarAnfitriao(anfitriao, 'A API retornou o anfitrião criado em formato inesperado.')
}

export async function atualizarAnfitriao(
  id,
  dados,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  const anfitriao = await requisicaoApi(`${ENDPOINT_ANFITRIOES}/${id}`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: dadosComuns(dados),
    protegerComCsrf: true,
  })
  return validarAnfitriao(
    anfitriao,
    'A API retornou o anfitrião atualizado em formato inesperado.',
    id,
  )
}

export async function alterarAtivacaoAnfitriao(
  id,
  ativo,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  if (typeof ativo !== 'boolean') {
    throw new TypeError('A situação do anfitrião deve ser verdadeira ou falsa.')
  }
  const anfitriao = await requisicaoApi(`${ENDPOINT_ANFITRIOES}/${id}/ativacao`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: { ativo },
    protegerComCsrf: true,
  })
  return validarAnfitriao(
    anfitriao,
    'A API retornou a situação do anfitrião em formato inesperado.',
    id,
  )
}
