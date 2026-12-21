import {
  ApiError,
  CODIGOS_ERRO_API,
  obterTokenCsrf,
  requisicaoApi,
} from './apiClient.js'

const ENDPOINT_AUTENTICACAO = '/api/autenticacao'

export { ApiError as AutenticacaoServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_AUTENTICACAO }
export { obterTokenCsrf }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

export function usuarioAutenticadoValido(usuario) {
  return Boolean(
    usuario
    && typeof usuario === 'object'
    && Number.isInteger(usuario.id)
    && possuiTexto(usuario.nome)
    && possuiTexto(usuario.email)
    && ['ADMIN', 'TUTOR', 'ANFITRIAO'].includes(usuario.perfil),
  )
}

function validarUsuarioAutenticado(usuario) {
  if (!usuarioAutenticadoValido(usuario)) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou o usuário autenticado em formato inesperado.',
    )
  }
  return usuario
}

export async function autenticar(
  { email, senha },
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  const usuario = await requisicaoApi(`${ENDPOINT_AUTENTICACAO}/login`, {
    fetchImpl,
    signal,
    method: 'POST',
    body: { email, senha },
    protegerComCsrf: true,
  })
  return validarUsuarioAutenticado(usuario)
}

export async function solicitarRecuperacaoSenha(
  email,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  await requisicaoApi(`${ENDPOINT_AUTENTICACAO}/recuperacao-senha/solicitacoes`, {
    fetchImpl,
    signal,
    method: 'POST',
    body: { email },
    protegerComCsrf: true,
    possuiResposta: false,
  })
}

export async function redefinirSenha(
  { token, novaSenha },
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  await requisicaoApi(`${ENDPOINT_AUTENTICACAO}/recuperacao-senha/redefinicoes`, {
    fetchImpl,
    signal,
    method: 'POST',
    body: { token, novaSenha },
    protegerComCsrf: true,
    possuiResposta: false,
  })
}

export async function consultarUsuarioAtual({ fetchImpl = globalThis.fetch, signal } = {}) {
  try {
    const usuario = await requisicaoApi(`${ENDPOINT_AUTENTICACAO}/usuario-atual`, {
      fetchImpl,
      signal,
    })
    return validarUsuarioAutenticado(usuario)
  } catch (erro) {
    if (erro instanceof ApiError && erro.statusHttp === 401) return null
    throw erro
  }
}

export async function logout({ fetchImpl = globalThis.fetch, signal } = {}) {
  try {
    await requisicaoApi(`${ENDPOINT_AUTENTICACAO}/logout`, {
      fetchImpl,
      signal,
      method: 'POST',
      protegerComCsrf: true,
      possuiResposta: false,
    })
  } catch (erro) {
    if (erro instanceof ApiError && erro.statusHttp === 401) return
    throw erro
  }
}
