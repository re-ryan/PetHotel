import assert from 'node:assert/strict'
import test from 'node:test'
import {
  AnuncioServiceError,
  CODIGOS_ERRO_ANUNCIO,
  alterarAtivacaoAnuncio,
  alterarDisponibilidadeAnuncio,
  anuncioValido,
  atualizarAnuncio,
  cadastrarAnuncio,
  enviarFotoAnuncio,
  excluirFotoAnuncio,
  fotoAnuncioValida,
  listarAnuncios,
} from './anuncioService.js'

const anuncioDaApi = {
  id: 8,
  nome: 'Recanto da Nina',
  descricao: 'Cuidado familiar.',
  tipoServico: 'PET_SITTING',
  cidade: 'Niterói',
  estado: 'RJ',
  capacidadeMaxima: 3,
  valorDiaria: 95.5,
  disponivel: true,
  ativo: true,
  especiesAceitas: [
    { id: 1, nome: 'Cão' },
    { id: 2, nome: 'Gato' },
  ],
  fotos: [],
  criadoEm: '2026-12-18T00:00:00',
  atualizadoEm: '2026-12-18T00:00:00',
}

const formulario = {
  nome: anuncioDaApi.nome,
  descricao: anuncioDaApi.descricao,
  tipoServico: anuncioDaApi.tipoServico,
  cidade: anuncioDaApi.cidade,
  estado: 'rj',
  capacidadeMaxima: '3',
  valorDiaria: '95.50',
  idEspecies: ['1', '2', '2'],
}

function comCsrf(responderRequisicao) {
  return async (url, opcoes) => {
    if (url === '/api/autenticacao/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' }),
      }
    }
    return responderRequisicao(url, opcoes)
  }
}

test('lista e valida os anúncios do anfitrião', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/anuncios')
    assert.equal(opcoes.method, 'GET')
    return { ok: true, status: 200, json: async () => [anuncioDaApi] }
  }

  assert.deepEqual(await listarAnuncios({ fetchImpl }), [anuncioDaApi])
})

test('cadastra anúncio normalizando números e espécies sem duplicação', async () => {
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anuncios')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['X-CSRF-TOKEN'], 'token-seguro')
    assert.deepEqual(JSON.parse(opcoes.body), {
      ...formulario,
      capacidadeMaxima: 3,
      valorDiaria: 95.5,
      idEspecies: [1, 2],
    })
    return { ok: true, status: 201, json: async () => anuncioDaApi }
  })

  assert.deepEqual(await cadastrarAnuncio(formulario, { fetchImpl }), anuncioDaApi)
})

test('atualiza somente os dados editáveis do anúncio', async () => {
  const dados = { ...formulario, ativo: false, disponivel: false, idAnfitriao: 999 }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anuncios/8')
    assert.equal(opcoes.method, 'PUT')
    const corpo = JSON.parse(opcoes.body)
    assert.equal(corpo.ativo, undefined)
    assert.equal(corpo.disponivel, undefined)
    assert.equal(corpo.idAnfitriao, undefined)
    return { ok: true, status: 200, json: async () => anuncioDaApi }
  })

  assert.deepEqual(await atualizarAnuncio(8, dados, { fetchImpl }), anuncioDaApi)
})

test('altera a disponibilidade pelo endpoint próprio', async () => {
  const indisponivel = { ...anuncioDaApi, disponivel: false }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anuncios/8/disponibilidade')
    assert.equal(opcoes.method, 'PUT')
    assert.deepEqual(JSON.parse(opcoes.body), { disponivel: false })
    return { ok: true, status: 200, json: async () => indisponivel }
  })

  assert.deepEqual(await alterarDisponibilidadeAnuncio(8, false, { fetchImpl }), indisponivel)
})

test('inativa o anúncio pelo endpoint próprio', async () => {
  const inativo = { ...anuncioDaApi, ativo: false }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anuncios/8/ativacao')
    assert.equal(opcoes.method, 'PUT')
    assert.deepEqual(JSON.parse(opcoes.body), { ativo: false })
    return { ok: true, status: 200, json: async () => inativo }
  })

  assert.deepEqual(await alterarAtivacaoAnuncio(8, false, { fetchImpl }), inativo)
})

test('rejeita listas e respostas fora do contrato', async () => {
  assert.equal(anuncioValido(anuncioDaApi), true)
  assert.equal(anuncioValido({ ...anuncioDaApi, especiesAceitas: [] }), false)

  await assert.rejects(
    listarAnuncios({
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => [{}] }),
    }),
    (erro) => erro instanceof AnuncioServiceError
      && erro.codigo === CODIGOS_ERRO_ANUNCIO.RESPOSTA_INVALIDA,
  )
})

test('valida identificadores e estados antes das alterações', async () => {
  await assert.rejects(
    atualizarAnuncio(0, {}, {}),
    (erro) => erro instanceof TypeError,
  )
  await assert.rejects(
    alterarDisponibilidadeAnuncio(8, 'não', {}),
    (erro) => erro instanceof TypeError,
  )
  await assert.rejects(
    alterarAtivacaoAnuncio(8, 'não', {}),
    (erro) => erro instanceof TypeError,
  )
})

test('envia fotografia em multipart sem definir manualmente o tipo do corpo', async () => {
  const foto = {
    id: 12,
    descricaoAlternativa: 'Área externa cercada',
    ordem: 1,
    urlConteudo: '/api/anuncios/8/fotos/12/conteudo',
  }
  const arquivo = new Blob([new Uint8Array([137, 80, 78, 71])], { type: 'image/png' })
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anuncios/8/fotos')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['Content-Type'], undefined)
    assert.equal(opcoes.body instanceof FormData, true)
    assert.equal(opcoes.body.get('descricaoAlternativa'), 'Área externa cercada')
    assert.equal(opcoes.body.get('arquivo').size, 4)
    return { ok: true, status: 201, json: async () => foto }
  })

  assert.deepEqual(
    await enviarFotoAnuncio(8, arquivo, ' Área externa cercada ', { fetchImpl }),
    foto,
  )
  assert.equal(fotoAnuncioValida(foto), true)
})

test('remove fotografia pelo anúncio proprietário', async () => {
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anuncios/8/fotos/12')
    assert.equal(opcoes.method, 'DELETE')
    return { ok: true, status: 204 }
  })

  await excluirFotoAnuncio(8, 12, { fetchImpl })
})

test('rejeita fotografia acima de 1 MB ou em formato não permitido', async () => {
  await assert.rejects(
    enviarFotoAnuncio(8, new Blob([new Uint8Array(1024 * 1024 + 1)], { type: 'image/png' })),
    (erro) => erro instanceof TypeError && erro.message.includes('1 MB'),
  )
  await assert.rejects(
    enviarFotoAnuncio(8, new Blob(['imagem'], { type: 'image/svg+xml' })),
    (erro) => erro instanceof TypeError && erro.message.includes('JPEG ou PNG'),
  )
})
