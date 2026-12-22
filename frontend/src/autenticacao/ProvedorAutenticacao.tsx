import { useEffect, useMemo, useState, type ReactNode } from 'react';
import { keycloak } from './keycloak';
import { ContextoAutenticacao, type Autenticacao, type EstadoAutenticacao } from './contexto';

// Renova o token quando faltarem menos de 30 segundos para a expiração.
const MARGEM_RENOVACAO_SEGUNDOS = 30;

// Evita inicializar o Keycloak duas vezes no modo estrito do React.
let inicializacao: Promise<boolean> | null = null;

function inicializarKeycloak(): Promise<boolean> {
  inicializacao ??= keycloak.init({
    onLoad: 'check-sso',
    pkceMethod: 'S256',
    silentCheckSsoRedirectUri: `${window.location.origin}/verificacao-sso.html`,
  });
  return inicializacao;
}

export function ProvedorAutenticacao({ children }: { children: ReactNode }) {
  const [estado, setEstado] = useState<EstadoAutenticacao>({ situacao: 'carregando' });

  useEffect(() => {
    inicializarKeycloak()
      .then((autenticado) => setEstado({ situacao: autenticado ? 'autenticado' : 'anonimo' }))
      .catch(() =>
        setEstado({ situacao: 'erro', mensagem: 'Não foi possível conectar ao serviço de login.' }),
      );
    keycloak.onAuthLogout = () => setEstado({ situacao: 'anonimo' });
  }, []);

  const autenticacao = useMemo<Autenticacao>(
    () => ({
      estado,
      entrar: () => void keycloak.login(),
      sair: () => void keycloak.logout({ redirectUri: window.location.origin }),
      obterToken: async () => {
        await keycloak.updateToken(MARGEM_RENOVACAO_SEGUNDOS);
        if (!keycloak.token) {
          throw new Error('Sessão expirada.');
        }
        return keycloak.token;
      },
    }),
    [estado],
  );

  return <ContextoAutenticacao.Provider value={autenticacao}>{children}</ContextoAutenticacao.Provider>;
}
