import assert from 'node:assert/strict'
import test from 'node:test'
import {
  CODIGOS_ERRO_STATUS,
  StatusServiceError,
  consultarStatus,
  statusValido,
} from './statusService.js'

const dadosValidos = {
  aplicacao: 'PetHotel',
  status: 'online',
  mensagem: 'Backend conectado com sucesso.',
}

test('consulta o endpoint e retorna os dados validados', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/status')
    assert.equal(opcoes.method, 'GET')
    assert.equal(opcoes.headers.Accept, 'application/json')

    return {
      ok: true,
      status: 200,
      json: async () => dadosValidos,
    }
  }

  const resultado = await consultarStatus({ fetchImpl })

  assert.deepEqual(resultado, dadosValidos)
})

test('classifica uma resposta HTTP sem sucesso', async () => {
  const fetchImpl = async () => ({ ok: false, status: 503 })

  await assert.rejects(
    consultarStatus({ fetchImpl }),
    (erro) => erro instanceof StatusServiceError
      && erro.codigo === CODIGOS_ERRO_STATUS.HTTP
      && erro.statusHttp === 503,
  )
})

test('classifica falhas de conexão', async () => {
  const fetchImpl = async () => {
    throw new TypeError('fetch failed')
  }

  await assert.rejects(
    consultarStatus({ fetchImpl }),
    (erro) => erro instanceof StatusServiceError
      && erro.codigo === CODIGOS_ERRO_STATUS.REDE,
  )
})

test('rejeita um corpo que não pode ser convertido para JSON', async () => {
  const fetchImpl = async () => ({
    ok: true,
    status: 200,
    json: async () => {
      throw new SyntaxError('JSON inválido')
    },
  })

  await assert.rejects(
    consultarStatus({ fetchImpl }),
    (erro) => erro instanceof StatusServiceError
      && erro.codigo === CODIGOS_ERRO_STATUS.RESPOSTA_INVALIDA,
  )
})

test('valida todos os campos do contrato', () => {
  assert.equal(statusValido(dadosValidos), true)
  assert.equal(statusValido({ ...dadosValidos, aplicacao: '' }), false)
  assert.equal(statusValido({ ...dadosValidos, status: 'offline' }), false)
  assert.equal(statusValido({ ...dadosValidos, mensagem: null }), false)
  assert.equal(statusValido(null), false)
})
