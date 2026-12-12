const ENDPOINT_AUTENTICACAO = '/api/autenticacao'

export const CODIGOS_ERRO_AUTENTICACAO = Object.freeze({
  HTTP: 'http',
  REDE: 'rede',
  RESPOSTA_INVALIDA: 'resposta-invalida',
})

export class AutenticacaoServiceError extends Error {
  constructor(codigo, mensagem, { statusHttp = null, causa } = {}) {
    super(mensagem, causa ? { cause: causa } : undefined)
    this.name = 'AutenticacaoServiceError'
    this.codigo = codigo
    this.statusHttp = statusHttp
  }
}

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

export function sessaoValida(sessao) {
  return Boolean(
    sessao
    && typeof sessao === 'object'
    && Number.isInteger(sessao.id)
    && possuiTexto(sessao.nome)
    && possuiTexto(sessao.email)
    && ['ADMIN', 'TUTOR', 'ANFITRIAO'].includes(sessao.perfil),
  )
}

async function lerErro(resposta) {
  try {
    const detalhes = await resposta.json()
    return detalhes.mensagem
  } catch {
    return null
  }
}

async function executarFetch(url, opcoes, fetchImpl) {
  try {
    return await fetchImpl(url, { credentials: 'same-origin', ...opcoes })
  } catch (erro) {
    if (erro?.name === 'AbortError') throw erro
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.REDE,
      'Não foi possível conectar ao backend.',
      { causa: erro },
    )
  }
}

export async function obterTokenCsrf({ fetchImpl = globalThis.fetch, signal } = {}) {
  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  const resposta = await executarFetch(`${ENDPOINT_AUTENTICACAO}/csrf`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  }, fetchImpl)

  if (!resposta.ok) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.HTTP,
      (await lerErro(resposta)) || `A API respondeu com o status ${resposta.status}.`,
      { statusHttp: resposta.status },
    )
  }

  let csrf
  try {
    csrf = await resposta.json()
  } catch (erro) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.RESPOSTA_INVALIDA,
      'A API retornou um token de segurança ilegível.',
      { causa: erro },
    )
  }

  if (!possuiTexto(csrf?.token) || !possuiTexto(csrf?.nomeCabecalho)) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.RESPOSTA_INVALIDA,
      'A API retornou um token de segurança inválido.',
    )
  }

  return csrf
}

export async function autenticar(
  { email, senha },
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  const csrf = await obterTokenCsrf({ fetchImpl, signal })
  const corpo = new URLSearchParams({ username: email, password: senha })
  const resposta = await executarFetch(`${ENDPOINT_AUTENTICACAO}/login`, {
    method: 'POST',
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8',
      [csrf.nomeCabecalho]: csrf.token,
    },
    body: corpo.toString(),
    signal,
  }, fetchImpl)

  if (!resposta.ok) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.HTTP,
      (await lerErro(resposta)) || 'Não foi possível entrar na plataforma.',
      { statusHttp: resposta.status },
    )
  }

  let sessao
  try {
    sessao = await resposta.json()
  } catch (erro) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.RESPOSTA_INVALIDA,
      'A API retornou uma sessão ilegível.',
      { causa: erro },
    )
  }

  if (!sessaoValida(sessao)) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.RESPOSTA_INVALIDA,
      'A API retornou uma sessão em formato inesperado.',
    )
  }

  return sessao
}

export async function consultarSessao({ fetchImpl = globalThis.fetch, signal } = {}) {
  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }

  const resposta = await executarFetch(`${ENDPOINT_AUTENTICACAO}/sessao`, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  }, fetchImpl)

  if (resposta.status === 401) return null

  if (!resposta.ok) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.HTTP,
      (await lerErro(resposta)) || `A API respondeu com o status ${resposta.status}.`,
      { statusHttp: resposta.status },
    )
  }

  let sessao
  try {
    sessao = await resposta.json()
  } catch (erro) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.RESPOSTA_INVALIDA,
      'A API retornou uma sessão ilegível.',
      { causa: erro },
    )
  }

  if (!sessaoValida(sessao)) {
    throw new AutenticacaoServiceError(
      CODIGOS_ERRO_AUTENTICACAO.RESPOSTA_INVALIDA,
      'A API retornou uma sessão em formato inesperado.',
    )
  }

  return sessao
}
