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

async function executarRequisicao(opcoes, fetchImpl) {
  let resposta

  try {
    resposta = await fetchImpl(ENDPOINT_USUARIOS, opcoes)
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

  const usuarioCriado = await executarRequisicao({
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
    },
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
