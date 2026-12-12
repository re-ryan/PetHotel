import assert from 'node:assert/strict'
import test from 'node:test'
import {
  AutenticacaoServiceError,
  CODIGOS_ERRO_AUTENTICACAO,
  autenticar,
  consultarSessao,
  obterTokenCsrf,
  sessaoValida,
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
    assert.equal(opcoes.headers['Content-Type'], 'application/x-www-form-urlencoded;charset=UTF-8')
    assert.equal(opcoes.body, 'username=ryan%40example.com&password=senha-segura')
    assert.equal(opcoes.credentials, 'same-origin')
    return respostaJson(sessaoDaApi)
  }

  assert.deepEqual(await autenticar({
    email: 'ryan@example.com',
    senha: 'senha-segura',
  }, { fetchImpl }), sessaoDaApi)
})

test('trata ausência de sessão como visitante, sem classificar como falha', async () => {
  const fetchImpl = async () => respostaJson({}, { ok: false, status: 401 })
  assert.equal(await consultarSessao({ fetchImpl }), null)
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

test('valida o contrato público da sessão sem aceitar senha', () => {
  assert.equal(sessaoValida(sessaoDaApi), true)
  assert.equal(sessaoValida({ ...sessaoDaApi, id: '1' }), false)
  assert.equal(sessaoValida({ ...sessaoDaApi, perfil: 'VISITANTE' }), false)
})
