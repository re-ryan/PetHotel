import { useEffect, useRef, useState } from 'react'
import cuidadoPetHotel from '../assets/cuidado-pethotel.png'
import { autenticar } from '../services/autenticacaoService.js'
import {
  UsuarioServiceError,
  atualizarTutor,
  cadastrarUsuario,
  inativarTutor,
} from '../services/usuarioService.js'

const FORMULARIO_INICIAL = {
  nome: '',
  email: '',
  senha: '',
}

function CadastroUsuarioDialog({
  onFechar,
  onAutenticado,
  onTutorAtualizado,
  onContaInativada,
  tutorInicial = null,
}) {
  const [formulario, setFormulario] = useState(FORMULARIO_INICIAL)
  const [enviando, setEnviando] = useState(false)
  const [erroCadastro, setErroCadastro] = useState('')
  const [errosCampos, setErrosCampos] = useState({})
  const [mensagemSucesso, setMensagemSucesso] = useState('')
  const [tutorGerenciado, setTutorGerenciado] = useState(
    tutorInicial ? { ...tutorInicial, ativo: true } : null,
  )
  const [podeGerenciar, setPodeGerenciar] = useState(Boolean(tutorInicial))
  const [editando, setEditando] = useState(false)
  const [confirmandoInativacao, setConfirmandoInativacao] = useState(false)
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
      const senhaInformada = formulario.senha
      const tutorCriado = await cadastrarUsuario(formulario)
      setTutorGerenciado(tutorCriado)
      setFormulario({ nome: tutorCriado.nome, email: tutorCriado.email, senha: '' })

      try {
        const sessao = await autenticar({ email: tutorCriado.email, senha: senhaInformada })
        setPodeGerenciar(true)
        setMensagemSucesso(`${tutorCriado.nome}, sua conta foi criada e a sessão foi iniciada.`)
        onAutenticado?.(sessao)
      } catch {
        setPodeGerenciar(false)
        setMensagemSucesso(`${tutorCriado.nome}, sua conta foi criada com sucesso.`)
        setErroCadastro('Entre com seu e-mail e sua senha para gerenciar a conta.')
      }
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

  const iniciarEdicao = () => {
    setFormulario({ nome: tutorGerenciado.nome, email: tutorGerenciado.email, senha: '' })
    setEditando(true)
    setConfirmandoInativacao(false)
    setErroCadastro('')
    setErrosCampos({})
    setMensagemSucesso('')
  }

  const cancelarEdicao = () => {
    setFormulario({ nome: tutorGerenciado.nome, email: tutorGerenciado.email, senha: '' })
    setEditando(false)
    setErroCadastro('')
    setErrosCampos({})
  }

  const enviarAtualizacao = async (evento) => {
    evento.preventDefault()
    setEnviando(true)
    setErroCadastro('')
    setErrosCampos({})
    setMensagemSucesso('')

    try {
      const tutorAtualizado = await atualizarTutor(tutorGerenciado.id, formulario)
      setTutorGerenciado(tutorAtualizado)
      setFormulario({ nome: tutorAtualizado.nome, email: tutorAtualizado.email, senha: '' })
      setEditando(false)
      setMensagemSucesso('Seus dados foram atualizados com sucesso.')
      onTutorAtualizado?.(tutorAtualizado)
    } catch (erro) {
      if (erro instanceof UsuarioServiceError) {
        setErroCadastro(erro.message)
        setErrosCampos(erro.campos)
      } else {
        setErroCadastro('Não foi possível atualizar seus dados.')
      }
    } finally {
      setEnviando(false)
    }
  }

  const desativarConta = async () => {
    setEnviando(true)
    setErroCadastro('')
    setMensagemSucesso('')

    try {
      await inativarTutor(tutorGerenciado.id)
      setTutorGerenciado((atual) => ({ ...atual, ativo: false }))
      setConfirmandoInativacao(false)
      setMensagemSucesso('Sua conta foi desativada e não aparece mais entre os usuários ativos.')
      onContaInativada?.()
    } catch (erro) {
      if (erro instanceof UsuarioServiceError) {
        setErroCadastro(erro.message)
      } else {
        setErroCadastro('Não foi possível desativar sua conta.')
      }
    } finally {
      setEnviando(false)
    }
  }

  const titulo = tutorGerenciado
    ? tutorGerenciado.ativo
      ? editando ? 'Edite seus dados' : 'Sua conta no PetHotel'
      : 'Conta desativada'
    : 'Crie sua conta'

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
            <span className="login-brand-mark" aria-hidden="true">🐾</span>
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
          <h2 id="register-title">{titulo}</h2>

          {!tutorGerenciado && (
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
            </form>
          )}

          {tutorGerenciado && (
            <div className="account-management">
              <div className="account-summary">
                <span>Perfil de tutor</span>
                <strong>{tutorGerenciado.nome}</strong>
                <p>{tutorGerenciado.email}</p>
              </div>

              {editando && (
                <form className="register-form" onSubmit={enviarAtualizacao}>
                  <label htmlFor="edit-name">Nome completo</label>
                  <input
                    id="edit-name"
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

                  <label htmlFor="edit-email">E-mail</label>
                  <input
                    id="edit-email"
                    name="email"
                    type="email"
                    value={formulario.email}
                    onChange={atualizarCampo}
                    aria-invalid={Boolean(errosCampos.email)}
                    autoComplete="email"
                    maxLength="150"
                    required
                  />
                  {errosCampos.email && <span className="field-error">{errosCampos.email}</span>}

                  <div className="register-actions">
                    <button className="register-submit" type="submit" disabled={enviando}>
                      {enviando ? 'Salvando...' : 'Salvar alterações'}
                    </button>
                    <button className="register-secondary" type="button" onClick={cancelarEdicao}>
                      Cancelar
                    </button>
                  </div>
                </form>
              )}

              {!podeGerenciar && tutorGerenciado.ativo && (
                <p className="account-status">Feche esta janela e entre na plataforma para gerenciar seus dados.</p>
              )}

              {podeGerenciar && !editando && tutorGerenciado.ativo && !confirmandoInativacao && (
                <div className="register-actions">
                  <button className="register-submit" type="button" onClick={iniciarEdicao}>
                    Editar meus dados
                  </button>
                  <button
                    className="register-danger"
                    type="button"
                    onClick={() => {
                      setConfirmandoInativacao(true)
                      setMensagemSucesso('')
                      setErroCadastro('')
                    }}
                  >
                    Desativar conta
                  </button>
                </div>
              )}

              {podeGerenciar && confirmandoInativacao && tutorGerenciado.ativo && (
                <div className="deactivation-confirm" role="alert">
                  <strong>Deseja realmente desativar sua conta?</strong>
                  <p>Ela deixará de aparecer nas consultas ativas, mas o registro será preservado.</p>
                  <div className="register-actions">
                    <button
                      className="register-danger"
                      type="button"
                      onClick={desativarConta}
                      disabled={enviando}
                    >
                      {enviando ? 'Desativando...' : 'Confirmar desativação'}
                    </button>
                    <button
                      className="register-secondary"
                      type="button"
                      onClick={() => setConfirmandoInativacao(false)}
                      disabled={enviando}
                    >
                      Manter conta
                    </button>
                  </div>
                </div>
              )}

              {!tutorGerenciado.ativo && (
                <p className="account-status">O cadastro foi preservado, mas a conta está inativa.</p>
              )}

              {erroCadastro && <p className="register-message error" role="alert">{erroCadastro}</p>}
              {mensagemSucesso && (
                <p className="register-message success" role="status">{mensagemSucesso}</p>
              )}
            </div>
          )}

        </div>
      </section>
    </div>
  )
}

export default CadastroUsuarioDialog
