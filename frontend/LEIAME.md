# Frontend

Interface web da equipe do fundo, em React com TypeScript e Vite. O login é feito no Keycloak do fundo (fluxo de autorização com PKCE), e o token obtido é enviado ao backend em cada chamada.

## Comandos

```bash
npm ci               # instala as dependências
npm run dev          # servidor de desenvolvimento em http://localhost:5173
npm run testar       # testes automatizados
npm run verificar    # análise estática do código
npm run build        # compilação para produção, na pasta dist/
```

Para testar o login localmente, inicie antes o ambiente local (`../local`) e o backend (`../backend`). Em desenvolvimento, as chamadas a `/api` são encaminhadas ao backend em `http://localhost:8080`.

## Configuração

Os endereços do Keycloak podem ser alterados copiando `.env.exemplo` para `.env.local`:

| Variável | Uso | Valor local padrão |
| --- | --- | --- |
| `VITE_IDENTIDADE_URL` | Endereço do Keycloak | `http://localhost:8180` |
| `VITE_IDENTIDADE_REALM` | Realm do fundo | `fundo-demonstracao` |
| `VITE_IDENTIDADE_CLIENTE` | Cliente da interface web | `frontend-web` |

Em contêiner, a mesma imagem serve a todos os fundos. O servidor web gera `/configuracao.js` na inicialização, com as variáveis `IDENTIDADE_URL`, `IDENTIDADE_REALM` e `IDENTIDADE_CLIENTE`, que têm precedência sobre as da tabela. A configuração do servidor está em `servidor/`.
