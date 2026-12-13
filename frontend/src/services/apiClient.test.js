import assert from 'node:assert/strict'
import test from 'node:test'
import { obterTokenCsrf } from './apiClient.js'

test('usa o valor puro do cookie CSRF definido pelo Spring Security para a SPA', async () => {
  const documentoAnterior = globalThis.document
  globalThis.document = { cookie: 'preferencia=compacta; XSRF-TOKEN=token-do-cookie' }

  try {
    const fetchImpl = async () => ({
      ok: true,
      status: 200,
      json: async () => ({
        token: 'token-codificado-contra-breach',
        nomeCabecalho: 'X-XSRF-TOKEN',
      }),
    })

    assert.deepEqual(await obterTokenCsrf({ fetchImpl }), {
      token: 'token-do-cookie',
      nomeCabecalho: 'X-XSRF-TOKEN',
    })
  } finally {
    if (documentoAnterior === undefined) {
      delete globalThis.document
    } else {
      globalThis.document = documentoAnterior
    }
  }
})
