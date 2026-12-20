import assert from 'node:assert/strict'
import test from 'node:test'
import {
  CatalogoServiceError,
  CODIGOS_ERRO_CATALOGO,
  anuncioCatalogoValido,
  buscarAnuncioCatalogo,
  listarCatalogo,
} from './catalogoService.js'

const anuncio = {
  id: 8,
  nome: 'Recanto da Nina',
  descricao: 'Cuidado familiar.',
  tipoServico: 'PET_SITTING',
  cidade: 'Niterói',
  estado: 'RJ',
  capacidadeMaxima: 3,
  valorDiaria: 95.5,
  disponivel: true,
  nomeAnfitriao: 'Cantinho da Ana',
  especiesAceitas: [
    { id: 1, nome: 'Cão' },
    { id: 2, nome: 'Gato' },
  ],
  fotos: [
    {
      id: 12,
      descricaoAlternativa: 'Área externa cercada',
      ordem: 1,
      urlConteudo: '/api/catalogo/fotos/12',
    },
  ],
}

test('lista e valida os anúncios ativos do catálogo', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/catalogo/anuncios')
    assert.equal(opcoes.method, 'GET')
    return { ok: true, status: 200, json: async () => [anuncio] }
  }

  assert.deepEqual(await listarCatalogo({ fetchImpl }), [anuncio])
  assert.equal(anuncioCatalogoValido(anuncio), true)
})

test('consulta um anúncio específico do catálogo', async () => {
  const fetchImpl = async (url) => {
    assert.equal(url, '/api/catalogo/anuncios/8')
    return { ok: true, status: 200, json: async () => anuncio }
  }

  assert.deepEqual(await buscarAnuncioCatalogo(8, { fetchImpl }), anuncio)
})

test('rejeita catálogo e identificador fora do contrato', async () => {
  await assert.rejects(
    listarCatalogo({
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => [{}] }),
    }),
    (erro) => erro instanceof CatalogoServiceError
      && erro.codigo === CODIGOS_ERRO_CATALOGO.RESPOSTA_INVALIDA,
  )
  await assert.rejects(
    buscarAnuncioCatalogo(0),
    (erro) => erro instanceof TypeError,
  )
})
