const ENDPOINT_CSRF = '/api/autenticacao/csrf'
const COOKIE_CSRF = 'XSRF-TOKEN'

export const CODIGOS_ERRO_API = Object.freeze({
  HTTP: 'http',
  REDE: 'rede',
  RESPOSTA_INVALIDA: 'resposta-invalida',
})

export class ApiError extends Error {
  constructor(codigo, mensagem, { statusHttp = null, campos = {}, causa } = {}) {
    super(mensagem, causa ? { cause: causa } : undefined)
    this.name = 'ApiError'
    this.codigo = codigo
    this.statusHttp = statusHttp
    this.campos = campos
  }
}

function validarFetch(fetchImpl) {
  if (typeof fetchImpl !== 'function') {
    throw new TypeError('Uma implementação de fetch é obrigatória.')
  }
}

async function executarFetch(url, opcoes, fetchImpl) {
  try {
    return await fetchImpl(url, { credentials: 'same-origin', ...opcoes })
  } catch (erro) {
    if (erro?.name === 'AbortError') throw erro
    throw new ApiError(
      CODIGOS_ERRO_API.REDE,
      'Não foi possível conectar ao backend.',
      { causa: erro },
    )
  }
}

async function lerJson(resposta, mensagem) {
  try {
    return await resposta.json()
  } catch (erro) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      mensagem,
      { causa: erro },
    )
  }
}

async function lerErroHttp(resposta) {
  try {
    const detalhes = await resposta.json()
    return {
      mensagem: detalhes.mensagem,
      campos: detalhes.campos && typeof detalhes.campos === 'object' ? detalhes.campos : {},
    }
  } catch {
    return { mensagem: null, campos: {} }
  }
}

function lerCookie(nome) {
  if (typeof document === 'undefined' || typeof document.cookie !== 'string') return null
  const prefixo = `${encodeURIComponent(nome)}=`
  const item = document.cookie
    .split(';')
    .map((parte) => parte.trim())
    .find((parte) => parte.startsWith(prefixo))
  return item ? decodeURIComponent(item.slice(prefixo.length)) : null
}

export async function obterTokenCsrf({ fetchImpl = globalThis.fetch, signal } = {}) {
  validarFetch(fetchImpl)
  const resposta = await executarFetch(ENDPOINT_CSRF, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal,
  }, fetchImpl)

  if (!resposta.ok) {
    const erro = await lerErroHttp(resposta)
    throw new ApiError(
      CODIGOS_ERRO_API.HTTP,
      erro.mensagem || `A API respondeu com o status ${resposta.status}.`,
      { statusHttp: resposta.status, campos: erro.campos },
    )
  }

  const csrf = await lerJson(resposta, 'A API retornou um token de segurança ilegível.')
  if (
    typeof csrf?.token !== 'string'
    || csrf.token.length === 0
    || typeof csrf?.nomeCabecalho !== 'string'
    || csrf.nomeCabecalho.length === 0
  ) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou um token de segurança inválido.',
    )
  }

  return { ...csrf, token: lerCookie(COOKIE_CSRF) || csrf.token }
}

export async function requisicaoApi(
  url,
  {
    fetchImpl = globalThis.fetch,
    signal,
    method = 'GET',
    body,
    headers = {},
    protegerComCsrf = false,
    possuiResposta = true,
  } = {},
) {
  validarFetch(fetchImpl)
  const cabecalhos = { Accept: 'application/json', ...headers }
  const multipart = typeof FormData !== 'undefined' && body instanceof FormData

  if (body !== undefined && !multipart && !cabecalhos['Content-Type']) {
    cabecalhos['Content-Type'] = 'application/json'
  }

  if (protegerComCsrf) {
    const csrf = await obterTokenCsrf({ fetchImpl, signal })
    cabecalhos[csrf.nomeCabecalho] = csrf.token
  }

  const resposta = await executarFetch(url, {
    method,
    headers: cabecalhos,
    body: body === undefined || typeof body === 'string' || multipart ? body : JSON.stringify(body),
    signal,
  }, fetchImpl)

  if (!resposta.ok) {
    const erro = await lerErroHttp(resposta)
    throw new ApiError(
      CODIGOS_ERRO_API.HTTP,
      erro.mensagem || `A API respondeu com o status ${resposta.status}.`,
      { statusHttp: resposta.status, campos: erro.campos },
    )
  }

  if (!possuiResposta) return undefined
  return lerJson(resposta, 'A API retornou uma resposta que não pôde ser lida.')
}
