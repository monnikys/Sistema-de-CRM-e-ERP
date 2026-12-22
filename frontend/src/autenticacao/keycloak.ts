import Keycloak from 'keycloak-js';

/**
 * Cliente do Keycloak do fundo. Os valores padrão apontam para o ambiente local
 * (pasta local/ do repositório).
 */
export const keycloak = new Keycloak({
  url: import.meta.env.VITE_IDENTIDADE_URL ?? 'http://localhost:8180',
  realm: import.meta.env.VITE_IDENTIDADE_REALM ?? 'fundo-demonstracao',
  clientId: import.meta.env.VITE_IDENTIDADE_CLIENTE ?? 'frontend-web',
});
