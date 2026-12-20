import { useEffect, useState } from 'react'
import {
  AnimalServiceError,
  listarAnimais,
} from '../services/animalService.js'
import {
  CatalogoServiceError,
  listarCatalogo,
} from '../services/catalogoService.js'
import SolicitarReservaDialog from './SolicitarReservaDialog.jsx'

const ROTULOS_SERVICO = {
  HOTEL: 'Hotel',
  CRECHE: 'Creche',
  PET_SITTING: 'Pet sitting',
}

const FORMATADOR_MOEDA = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
})

function CatalogoDialog({ onFechar, onGerenciarAnimais }) {
  const [anuncios, setAnuncios] = useState([])
  const [animais, setAnimais] = useState([])
  const [anuncioSelecionado, setAnuncioSelecionado] = useState(null)
  const [carregando, setCarregando] = useState(true)
  const [erro, setErro] = useState('')

  useEffect(() => {
    const controller = new AbortController()
    const overflowAnterior = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    Promise.all([
      listarCatalogo({ signal: controller.signal }),
      listarAnimais({ signal: controller.signal }),
    ])
      .then(([anunciosRecebidos, animaisRecebidos]) => {
        setAnuncios(anunciosRecebidos)
        setAnimais(animaisRecebidos)
      })
      .catch((falha) => {
        if (falha?.name !== 'AbortError') {
          setErro(falha instanceof CatalogoServiceError || falha instanceof AnimalServiceError
            ? falha.message
            : 'Não foi possível carregar os anúncios e seus animais.')
        }
      })
      .finally(() => {
        if (!controller.signal.aborted) setCarregando(false)
      })

    return () => {
      controller.abort()
      document.body.style.overflow = overflowAnterior
    }
  }, [onFechar])

  useEffect(() => {
    const fecharComEscape = (evento) => {
      if (evento.key !== 'Escape') return
      if (anuncioSelecionado) {
        setAnuncioSelecionado(null)
      } else {
        onFechar()
      }
    }
    document.addEventListener('keydown', fecharComEscape)
    return () => document.removeEventListener('keydown', fecharComEscape)
  }, [anuncioSelecionado, onFechar])

  return (
    <div
      className="catalog-overlay"
      onMouseDown={(evento) => evento.target === evento.currentTarget && onFechar()}
    >
      <section
        className="catalog-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="catalog-title"
      >
        <header className="catalog-heading">
          <div>
            <span className="eyebrow">Catálogo PetHotel</span>
            <h2 id="catalog-title">Encontre um anfitrião para seu pet</h2>
            <p>Anúncios ativos de anfitriões contratados pela plataforma.</p>
          </div>
          <button type="button" aria-label="Fechar catálogo" onClick={onFechar}>×</button>
        </header>

        <div className="catalog-content">
          {carregando && <p className="catalog-feedback">Carregando anúncios...</p>}
          {erro && <p className="catalog-feedback error" role="alert">{erro}</p>}
          {!carregando && !erro && anuncios.length === 0 && (
            <p className="catalog-feedback">Ainda não há anúncios publicados.</p>
          )}

          <div className="catalog-grid">
            {anuncios.map((anuncio) => {
              const foto = anuncio.fotos[0]
              return (
                <article className="catalog-card" key={anuncio.id}>
                  <div className={`catalog-media ${foto ? '' : 'empty'}`}>
                    {foto ? (
                      <img
                        src={foto.urlConteudo}
                        alt={foto.descricaoAlternativa || `Fotografia de ${anuncio.nome}`}
                      />
                    ) : <span>Fotografia ainda não adicionada</span>}
                    <span className={`catalog-availability ${anuncio.disponivel ? 'available' : 'paused'}`}>
                      {anuncio.disponivel ? 'Aceitando solicitações' : 'Temporariamente pausado'}
                    </span>
                  </div>
                  <div className="catalog-card-content">
                    <span>{ROTULOS_SERVICO[anuncio.tipoServico]}</span>
                    <h3>{anuncio.nome}</h3>
                    <p className="catalog-host">por {anuncio.nomeAnfitriao} · {anuncio.cidade}/{anuncio.estado}</p>
                    <p className="catalog-description">{anuncio.descricao}</p>
                    <ul>
                      {anuncio.especiesAceitas.map((especie) => (
                        <li key={especie.id}>{especie.nome}</li>
                      ))}
                    </ul>
                    <div className="catalog-price">
                      <strong>{FORMATADOR_MOEDA.format(anuncio.valorDiaria)}</strong>
                      <span>por animal/dia · até {anuncio.capacidadeMaxima}</span>
                    </div>
                    <button
                      className="catalog-request"
                      type="button"
                      disabled={!anuncio.disponivel}
                      onClick={() => setAnuncioSelecionado(anuncio)}
                    >
                      {anuncio.disponivel ? 'Solicitar reserva' : 'Indisponível'}
                    </button>
                  </div>
                </article>
              )
            })}
          </div>
        </div>
      </section>
      {anuncioSelecionado && (
        <SolicitarReservaDialog
          anuncio={anuncioSelecionado}
          animais={animais}
          onFechar={() => setAnuncioSelecionado(null)}
          onGerenciarAnimais={onGerenciarAnimais}
        />
      )}
    </div>
  )
}

export default CatalogoDialog
