import { AutenticacaoServiceError, obterTokenCsrf } from './autenticacaoService.js'

const ENDPOINT_USUARIOS = '/api/usuarios'

export const CODIGOS_ERRO_USUARIO = Object.freeze({
  HTTP: 'http',
  REDE: 'rede',
  RESPOSTA_INVALIDA: 'resposta-invalida',
})

export class UsuarioServiceError extends Error {
  constructor(codigo, mensagem, { statusHttp = null, campos = {}, causa } = {}) {
    super(mensagem, causa ? { cause: causa } : undefined)
    this.name = 'UsuarioServiceError'
    this.codigo = codigo
    this.statusHttp = statusHttp
    this.campos = campos
  }
}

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

async function prepararTokenCsrf(fetchImpl, signal) {
  try {
    return await obterTokenCsrf({ fetchImpl, signal })
  } catch (erro) {
    if (erro?.name === 'AbortError') throw erro
    if (erro instanceof AutenticacaoServiceError) {
      throw new UsuarioServiceError(erro.codigo, erro.message, {
        statusHttp: erro.statusHttp,
        causa: erro,
      })
    }
    throw erro
  }
}

async function executarRequisicao(url, opcoes, fetchImpl, { possuiResposta = true } = {}) {
  let resposta

  try {
    resposta = await fetchImpl(url, opcoes)
  } catch (erro) {
    if (erro?.name === 'AbortError') {
      throw erro
    }

    throw new UsuarioServiceError(
      CODIGOS_ERRO_USUARIO.REDE,
      'Não foi possível conectar ao backend.',
      { causa: erro },
    )
  }

  if (!resposta.ok) {
    let detalhes = {}

    try {
      detalhes = await resposta.json()
    } catch {
      detalhes = {}
    }

    throw new UsuarioServiceError(
      CODIGOS_ERRO_USUARIO.HTTP,
      detalhes.mensagem || `A API respondeu com o status ${resposta.status}.`,
      {
        statusHttp: resposta.status,
        campos: detalhes.campos && typeof detalhes.campos === 'object' ? detalhes.campos : {},
      },
    )
  }

  if (!possuiResposta) {
    return undefined
  }

  try {
    return await resposta.json()
  } catch (erro) {
    throw new UsuarioServiceError(
      CODIGOS_ERRO_USUARIO.RESPOSTA_INVALIDA,
      'A API retornou uma resposta que não pôde ser lida.',
      { causa: erro },
    )
  }
}

export async function cadastrarUsuario(usuario, { fetchImpl = globalThis.fetch, signal } = {}) {
  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  const csrf = await prepararTokenCsrf(fetchImpl, signal)
  const usuarioCriado = await executarRequisicao(ENDPOINT_USUARIOS, {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
      [csrf.nomeCabecalho]: csrf.token,
    },
    credentials: 'same-origin',
    body: JSON.stringify(usuario),
    signal,
  }, fetchImpl)

  if (!usuarioValido(usuarioCriado)) {
    throw new UsuarioServiceError(
      CODIGOS_ERRO_USUARIO.RESPOSTA_INVALIDA,
      'A API retornou o usuário criado em formato inesperado.',
    )
  }

  return usuarioCriado
}

export async function atualizarTutor(id, dados, { fetchImpl = globalThis.fetch, signal } = {}) {
  validarId(id)

  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  const csrf = await prepararTokenCsrf(fetchImpl, signal)
  const tutorAtualizado = await executarRequisicao(`${ENDPOINT_USUARIOS}/${id}`, {
    method: 'PUT',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
      [csrf.nomeCabecalho]: csrf.token,
    },
    credentials: 'same-origin',
    body: JSON.stringify({ nome: dados.nome, email: dados.email }),
    signal,
  }, fetchImpl)

  if (!usuarioValido(tutorAtualizado) || tutorAtualizado.id !== id) {
    throw new UsuarioServiceError(
      CODIGOS_ERRO_USUARIO.RESPOSTA_INVALIDA,
      'A API retornou o tutor atualizado em formato inesperado.',
    )
  }

  return tutorAtualizado
}

export async function inativarTutor(id, { fetchImpl = globalThis.fetch, signal } = {}) {
  validarId(id)

  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  const csrf = await prepararTokenCsrf(fetchImpl, signal)
  await executarRequisicao(`${ENDPOINT_USUARIOS}/${id}`, {
    method: 'DELETE',
    headers: {
      Accept: 'application/json',
      [csrf.nomeCabecalho]: csrf.token,
    },
    credentials: 'same-origin',
    signal,
  }, fetchImpl, { possuiResposta: false })
}
