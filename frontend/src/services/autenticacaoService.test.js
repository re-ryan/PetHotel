import assert from 'node:assert/strict'
import test from 'node:test'
import {
  AutenticacaoServiceError,
  CODIGOS_ERRO_AUTENTICACAO,
  autenticar,
  consultarUsuarioAtual,
  logout,
  obterTokenCsrf,
  usuarioAutenticadoValido,
} from './autenticacaoService.js'

const sessaoDaApi = {
  id: 1,
  nome: 'Ryan',
  email: 'ryan@example.com',
  perfil: 'TUTOR',
}

const respostaJson = (corpo, { ok = true, status = 200 } = {}) => ({
  ok,
  status,
  json: async () => corpo,
})

test('obtém o token CSRF e preserva a sessão do navegador', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/autenticacao/csrf')
    assert.equal(opcoes.method, 'GET')
    assert.equal(opcoes.credentials, 'same-origin')
    return respostaJson({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' })
  }

  assert.deepEqual(await obterTokenCsrf({ fetchImpl }), {
    token: 'token-seguro',
    nomeCabecalho: 'X-CSRF-TOKEN',
  })
})

test('autentica com e-mail e senha protegidos pelo token CSRF', async () => {
  let chamada = 0
  const fetchImpl = async (url, opcoes) => {
    chamada += 1
    if (chamada === 1) {
      return respostaJson({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' })
    }

    assert.equal(url, '/api/autenticacao/login')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['X-CSRF-TOKEN'], 'token-seguro')
    assert.equal(opcoes.headers['Content-Type'], 'application/json')
    assert.deepEqual(JSON.parse(opcoes.body), {
      email: 'ryan@example.com',
      senha: 'senha-segura',
    })
    assert.equal(opcoes.credentials, 'same-origin')
    return respostaJson(sessaoDaApi)
  }

  assert.deepEqual(await autenticar({
    email: 'ryan@example.com',
    senha: 'senha-segura',
  }, { fetchImpl }), sessaoDaApi)
})

test('trata ausência de usuário autenticado como visitante', async () => {
  const fetchImpl = async () => respostaJson({}, { ok: false, status: 401 })
  assert.equal(await consultarUsuarioAtual({ fetchImpl }), null)
})

test('preserva a mensagem genérica de credenciais inválidas', async () => {
  let chamada = 0
  const fetchImpl = async () => {
    chamada += 1
    if (chamada === 1) {
      return respostaJson({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' })
    }
    return respostaJson(
      { mensagem: 'E-mail ou senha inválidos.' },
      { ok: false, status: 401 },
    )
  }

  await assert.rejects(
    autenticar({ email: 'ryan@example.com', senha: 'incorreta' }, { fetchImpl }),
    (erro) => erro instanceof AutenticacaoServiceError
      && erro.codigo === CODIGOS_ERRO_AUTENTICACAO.HTTP
      && erro.statusHttp === 401
      && erro.message === 'E-mail ou senha inválidos.',
  )
})

test('realiza logout protegido por CSRF sem tentar ler a resposta vazia', async () => {
  let chamada = 0
  let tentouLerCorpo = false
  const fetchImpl = async (url, opcoes) => {
    chamada += 1
    if (chamada === 1) {
      return respostaJson({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' })
    }
    assert.equal(url, '/api/autenticacao/logout')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['X-CSRF-TOKEN'], 'token-seguro')
    return {
      ok: true,
      status: 204,
      json: async () => {
        tentouLerCorpo = true
      },
    }
  }

  assert.equal(await logout({ fetchImpl }), undefined)
  assert.equal(tentouLerCorpo, false)
})

test('conclui o logout local quando o token já não é aceito pelo backend', async () => {
  let chamada = 0
  const fetchImpl = async () => {
    chamada += 1
    if (chamada === 1) {
      return respostaJson({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' })
    }
    return respostaJson(
      { mensagem: 'Faça login para acessar este recurso.' },
      { ok: false, status: 401 },
    )
  }

  assert.equal(await logout({ fetchImpl }), undefined)
})

test('valida o contrato público do usuário autenticado sem aceitar senha', () => {
  assert.equal(usuarioAutenticadoValido(sessaoDaApi), true)
  assert.equal(usuarioAutenticadoValido({ ...sessaoDaApi, id: '1' }), false)
  assert.equal(usuarioAutenticadoValido({ ...sessaoDaApi, perfil: 'VISITANTE' }), false)
})
