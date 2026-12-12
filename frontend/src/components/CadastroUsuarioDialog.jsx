import { useEffect, useRef, useState } from 'react'
import cuidadoPetHotel from '../assets/cuidado-pethotel.png'
import {
  UsuarioServiceError,
  cadastrarUsuario,
} from '../services/usuarioService.js'

const FORMULARIO_INICIAL = {
  nome: '',
  email: '',
  senha: '',
}

function CadastroUsuarioDialog({ onFechar }) {
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const [enviando, setEnviando] = useState(false)
  const [erroCadastro, setErroCadastro] = useState('')
  const [errosCampos, setErrosCampos] = useState({})
  const [mensagemSucesso, setMensagemSucesso] = useState('')
  const campoNomeRef = useRef(null)

  useEffect(() => {
    const overflowAnterior = document.body.style.overflow
    const focarNome = window.requestAnimationFrame(() => campoNomeRef.current?.focus())
    const fecharComEscape = (evento) => {
      if (evento.key === 'Escape') {
        onFechar()
      }
    }

    document.body.style.overflow = 'hidden'
    document.addEventListener('keydown', fecharComEscape)

    return () => {
      window.cancelAnimationFrame(focarNome)
      document.body.style.overflow = overflowAnterior
      document.removeEventListener('keydown', fecharComEscape)
    }
  }, [onFechar])

  const atualizarCampo = (evento) => {
    const { name, value } = evento.target
    setFormulario((atual) => ({ ...atual, [name]: value }))
    setErrosCampos((atuais) => ({ ...atuais, [name]: undefined }))
    setErroCadastro('')
    setMensagemSucesso('')
  }

  const enviarCadastro = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setErroCadastro('')
    setErrosCampos({})
    setMensagemSucesso('')

    try {
      const tutorCriado = await cadastrarUsuario(formulario)
      setMensagemSucesso(`${tutorCriado.nome}, sua conta foi criada com sucesso.`)
      setFormulario(FORMULARIO_INICIAL)
    } catch (erro) {
      if (erro instanceof UsuarioServiceError) {
        setErroCadastro(erro.message)
        setErrosCampos(erro.campos)
      } else {
        setErroCadastro('Não foi possível concluir o cadastro.')
      }
    } finally {
      setEnviando(false)
    }
  }

  return (
    <div
      className="register-overlay"
      onMouseDown={(evento) => {
        if (evento.target === evento.currentTarget) {
          onFechar()
        }
      }}
    >
      <section
        className="register-dialog"
        role="dialog"
        aria-modal="true"
        aria-labelledby="register-title"
      >
        <div className="register-visual">
          <img src={cuidadoPetHotel} alt="Pet sitter recebendo um cão em um espaço acolhedor" />
          <div className="register-visual-shade" />
          <div className="register-visual-content">
            <span className="login-brand-mark" aria-hidden="true">P</span>
            <div>
              <span className="eyebrow">Para tutores</span>
              <h2>Encontre cuidado para quem faz parte da família.</h2>
              <p>Cadastre-se para encontrar espaços, serviços e solicitar reservas.</p>
            </div>
          </div>
        </div>

        <div className="register-form-panel">
          <button
            className="register-close"
            type="button"
            aria-label="Fechar tela de cadastro"
            onClick={onFechar}
          >
            ×
          </button>

          <span className="eyebrow">Sua conta no PetHotel</span>
          <h2 id="register-title">Crie sua conta</h2>

          <form className="register-form" onSubmit={enviarCadastro}>
            <label htmlFor="register-name">Nome completo</label>
            <input
              id="register-name"
              ref={campoNomeRef}
              name="nome"
              value={formulario.nome}
              onChange={atualizarCampo}
              aria-invalid={Boolean(errosCampos.nome)}
              autoComplete="name"
              maxLength="100"
              required
            />
            {errosCampos.nome && <span className="field-error">{errosCampos.nome}</span>}

            <label htmlFor="register-email">E-mail</label>
            <input
              id="register-email"
              name="email"
              type="email"
              value={formulario.email}
              onChange={atualizarCampo}
              aria-invalid={Boolean(errosCampos.email)}
              autoComplete="email"
              maxLength="150"
              placeholder="voce@exemplo.com"
              required
            />
            {errosCampos.email && <span className="field-error">{errosCampos.email}</span>}

            <label htmlFor="register-password">Senha</label>
            <input
              id="register-password"
              name="senha"
              type="password"
              value={formulario.senha}
              onChange={atualizarCampo}
              aria-invalid={Boolean(errosCampos.senha)}
              autoComplete="new-password"
              minLength="8"
              maxLength="72"
              placeholder="Mínimo de 8 caracteres"
              required
            />
            {errosCampos.senha && <span className="field-error">{errosCampos.senha}</span>}

            <button className="register-submit" type="submit" disabled={enviando}>
              {enviando ? 'Criando conta...' : 'Criar conta'}
            </button>

            {erroCadastro && <p className="register-message error" role="alert">{erroCadastro}</p>}
            {mensagemSucesso && (
              <p className="register-message success" role="status">{mensagemSucesso}</p>
            )}
          </form>

        </div>
      </section>
    </div>
  )
}

export default CadastroUsuarioDialog
