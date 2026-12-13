import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_USUARIOS = '/api/usuarios'

export { ApiError as UsuarioServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_USUARIO }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

export function usuarioValido(usuario) {
  return Boolean(
    usuario
    && typeof usuario === 'object'
    && Number.isInteger(usuario.id)
    && possuiTexto(usuario.nome)
    && possuiTexto(usuario.email)
    && usuario.perfil === 'TUTOR'
    && typeof usuario.ativo === 'boolean'
    && possuiTexto(usuario.criadoEm),
  )
}

function validarId(id) {
  if (!Number.isInteger(id) || id <= 0) {
    throw new TypeError('O identificador do tutor deve ser um número inteiro positivo.')
  }
}

function validarTutor(usuario, mensagem, idEsperado = null) {
  if (!usuarioValido(usuario) || (idEsperado !== null && usuario.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return usuario
}

export async function cadastrarUsuario(usuario, { fetchImpl = globalThis.fetch, signal } = {}) {
  const usuarioCriado = await requisicaoApi(ENDPOINT_USUARIOS, {
    fetchImpl,
    signal,
    method: 'POST',
    body: usuario,
    protegerComCsrf: true,
  })
  return validarTutor(usuarioCriado, 'A API retornou o usuário criado em formato inesperado.')
}

export async function atualizarTutor(id, dados, { fetchImpl = globalThis.fetch, signal } = {}) {
  validarId(id)
  const tutorAtualizado = await requisicaoApi(`${ENDPOINT_USUARIOS}/${id}`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: { nome: dados.nome, email: dados.email },
    protegerComCsrf: true,
  })
  return validarTutor(
    tutorAtualizado,
    'A API retornou o tutor atualizado em formato inesperado.',
    id,
  )
}

export async function inativarTutor(id, { fetchImpl = globalThis.fetch, signal } = {}) {
  validarId(id)
  await requisicaoApi(`${ENDPOINT_USUARIOS}/${id}`, {
    fetchImpl,
    signal,
    method: 'DELETE',
    protegerComCsrf: true,
    possuiResposta: false,
  })
}
