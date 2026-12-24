import { NavLink, Outlet } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { UsuarioAutenticado } from '../api/tipos';
import { useAutenticacao } from '../autenticacao/contexto';
import { PERFIS } from '../formatos';
import { ContextoSessao, permissoesDe } from '../sessao/contexto';
import { Aguarde } from './Aguarde';

/** Cabeçalho, menu e área de conteúdo das páginas do usuário autenticado. */
export function Estrutura() {
  const { sair } = useAutenticacao();
  const { dados: usuario, erro } = useConsulta<UsuarioAutenticado>('/api/sessao');
  const perfis = usuario?.perfis.filter((perfil) => perfil in PERFIS) ?? [];

  const permissoes = permissoesDe(usuario);

  return (
    <>
      <header className="cabecalho">
        <strong>Sistema de CRM e ERP</strong>
        {perfis.length > 0 && (
          <nav aria-label="Principal">
            <NavLink to="/" end>
              Entidade
            </NavLink>
            <NavLink to="/planos">Planos</NavLink>
            <NavLink to="/patrocinadores">Patrocinadores</NavLink>
            {permissoes.verAdesao && <NavLink to="/adesao">Adesão</NavLink>}
            {permissoes.verAtendimento && <NavLink to="/atendimento">Atendimento</NavLink>}
            {permissoes.verCobranca && <NavLink to="/cobranca">Cobrança</NavLink>}
            {permissoes.verParticipantes && <NavLink to="/participantes">Participantes</NavLink>}
            {permissoes.editarFundo && <NavLink to="/cargas">Cargas</NavLink>}
            {permissoes.verPrivacidade && <NavLink to="/privacidade">Privacidade</NavLink>}
            {permissoes.verAuditoria && <NavLink to="/auditoria">Auditoria</NavLink>}
            {permissoes.administrarAcessos && <NavLink to="/acessos">Acessos</NavLink>}
          </nav>
        )}
        <div className="usuario">
          {usuario && (
            <span>
              {usuario.nome ?? usuario.login}
              <small>{perfis.map((perfil) => PERFIS[perfil]).join(', ')}
                {usuario.acessoRestrito && ' (acesso restrito)'}</small>
            </span>
          )}
          <button type="button" className="secundario" onClick={sair}>
            Sair
          </button>
        </div>
      </header>
      <main className="conteudo">
        {!usuario && <Aguarde erro={erro} />}
        {usuario && perfis.length === 0 && (
          <p role="alert">
            Seu usuário ainda não tem um perfil de acesso. Solicite a liberação à administração do fundo.
          </p>
        )}
        {usuario && perfis.length > 0 && (
          <ContextoSessao.Provider value={usuario}>
            <Outlet />
          </ContextoSessao.Provider>
        )}
      </main>
    </>
  );
}
