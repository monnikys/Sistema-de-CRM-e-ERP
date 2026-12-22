import { useEffect, useState } from 'react';
import { useAutenticacao } from '../autenticacao/contexto';
import { buscarUsuarioAtual, type UsuarioAutenticado } from '../api/sessao';

const NOMES_PERFIS: Record<string, string> = {
  administrador: 'Administrador',
  gestor: 'Gestor',
  atendente: 'Atendente',
};

export function PaginaInicial() {
  const { obterToken, sair } = useAutenticacao();
  const [usuario, setUsuario] = useState<UsuarioAutenticado | null>(null);
  const [erro, setErro] = useState<string | null>(null);

  useEffect(() => {
    obterToken()
      .then(buscarUsuarioAtual)
      .then(setUsuario)
      .catch(() => setErro('Não foi possível carregar os dados do usuário.'));
  }, [obterToken]);

  const perfisConhecidos = usuario?.perfis.filter((perfil) => perfil in NOMES_PERFIS) ?? [];

  return (
    <main className="cartao">
      <h1>Sistema de CRM e ERP</h1>
      {erro && <p role="alert">{erro}</p>}
      {!erro && !usuario && <p>Carregando...</p>}
      {usuario && (
        <>
          <p>
            Bem-vindo(a), <strong>{usuario.nome ?? usuario.login}</strong>.
          </p>
          <p>
            Perfis:{' '}
            {perfisConhecidos.length > 0
              ? perfisConhecidos.map((perfil) => NOMES_PERFIS[perfil]).join(', ')
              : 'nenhum perfil atribuído'}
          </p>
        </>
      )}
      <button type="button" onClick={sair}>
        Sair
      </button>
    </main>
  );
}
