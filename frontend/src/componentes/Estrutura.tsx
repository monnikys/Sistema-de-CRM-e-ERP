import { NavLink, Outlet } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { UsuarioAutenticado } from '../api/tipos';
import { useAutenticacao } from '../autenticacao/contexto';
import { PERFIS } from '../formatos';
import { ContextoSessao } from '../sessao/contexto';
import { Aguarde } from './Aguarde';

/** Cabeçalho, menu e área de conteúdo das páginas do usuário autenticado. */
export function Estrutura() {
  const { sair } = useAutenticacao();
  const { dados: usuario, erro } = useConsulta<UsuarioAutenticado>('/api/sessao');
  const perfis = usuario?.perfis.filter((perfil) => perfil in PERFIS) ?? [];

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
            <NavLink to="/participantes">Participantes</NavLink>
          </nav>
        )}
        <div className="usuario">
          {usuario && (
            <span>
              {usuario.nome ?? usuario.login}
              <small>{perfis.map((perfil) => PERFIS[perfil]).join(', ')}</small>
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
