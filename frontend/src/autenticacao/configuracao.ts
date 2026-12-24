/** Endereços do Keycloak do fundo. */
export interface ConfiguracaoIdentidade {
  url: string;
  realm: string;
  clientId: string;
}

declare global {
  interface Window {
    /** Definida por /configuracao.js, para que a mesma imagem sirva a todos os fundos. */
    configuracaoPlataforma?: {
      identidadeUrl?: string;
      identidadeRealm?: string;
      identidadeCliente?: string;
    };
  }
}

/**
 * Usa a configuração do ambiente e, na falta dela, as variáveis de desenvolvimento. Os valores
 * padrão apontam para o ambiente local (pasta local/ do repositório).
 */
export function lerConfiguracaoIdentidade(): ConfiguracaoIdentidade {
  const ambiente = window.configuracaoPlataforma ?? {};
  return {
    url: ambiente.identidadeUrl || import.meta.env.VITE_IDENTIDADE_URL || 'http://localhost:8180',
    realm: ambiente.identidadeRealm || import.meta.env.VITE_IDENTIDADE_REALM || 'fundo-demonstracao',
    clientId: ambiente.identidadeCliente || import.meta.env.VITE_IDENTIDADE_CLIENTE || 'frontend-web',
  };
}
