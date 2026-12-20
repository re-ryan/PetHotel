import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_ANUNCIOS = '/api/anuncios'
const TIPOS_SERVICO = new Set(['HOTEL', 'CRECHE', 'PET_SITTING'])
const TIPOS_IMAGEM = new Set(['image/jpeg', 'image/png'])
const TAMANHO_MAXIMO_FOTO = 1024 * 1024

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

export function fotoAnuncioValida(foto) {
  return Boolean(
    foto
    && typeof foto === 'object'
    && Number.isInteger(foto.id)
    && foto.id > 0
    && (foto.descricaoAlternativa === null || typeof foto.descricaoAlternativa === 'string')
    && Number.isInteger(foto.ordem)
    && foto.ordem > 0
    && possuiTexto(foto.urlConteudo),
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
    && Array.isArray(anuncio.fotos)
    && anuncio.fotos.length <= 5
    && anuncio.fotos.every(fotoAnuncioValida)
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

export async function enviarFotoAnuncio(
  idAnuncio,
  arquivo,
  descricaoAlternativa = '',
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(idAnuncio)
  if (!arquivo || typeof arquivo.size !== 'number' || !possuiTexto(arquivo.type)) {
    throw new TypeError('Selecione uma fotografia JPEG ou PNG.')
  }
  if (!TIPOS_IMAGEM.has(arquivo.type)) {
    throw new TypeError('A fotografia deve estar no formato JPEG ou PNG.')
  }
  if (arquivo.size <= 0 || arquivo.size > TAMANHO_MAXIMO_FOTO) {
    throw new TypeError('A fotografia deve possuir no máximo 1 MB.')
  }
  if (typeof descricaoAlternativa !== 'string' || descricaoAlternativa.trim().length > 160) {
    throw new TypeError('A descrição da fotografia deve ter no máximo 160 caracteres.')
  }

  const corpo = new FormData()
  corpo.append('arquivo', arquivo)
  corpo.append('descricaoAlternativa', descricaoAlternativa.trim())
  const foto = await requisicaoApi(`${ENDPOINT_ANUNCIOS}/${idAnuncio}/fotos`, {
    fetchImpl,
    signal,
    method: 'POST',
    body: corpo,
    protegerComCsrf: true,
  })
  if (!fotoAnuncioValida(foto)) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou a fotografia criada em formato inesperado.',
    )
  }
  return foto
}

export async function excluirFotoAnuncio(
  idAnuncio,
  idFoto,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(idAnuncio)
  validarId(idFoto)
  await requisicaoApi(`${ENDPOINT_ANUNCIOS}/${idAnuncio}/fotos/${idFoto}`, {
    fetchImpl,
    signal,
    method: 'DELETE',
    protegerComCsrf: true,
    possuiResposta: false,
  })
}
