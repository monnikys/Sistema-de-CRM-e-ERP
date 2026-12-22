# Identidade, SSO e segundo fator

Descreve como a equipe do fundo entra na plataforma e como ligar o Keycloak ao diretório corporativo de um fundo.

## Formas de entrada

| Forma | Quando usar | Segundo fator |
| --- | --- | --- |
| SSO por OpenID Connect | Diretórios que oferecem OpenID Connect; opção preferida | Exigido pela plataforma |
| SSO por SAML 2.0 | Diretórios que só oferecem SAML | Exigido pela plataforma |
| Usuário e senha no Keycloak | Contas de implantação e de contingência | Exigido pela plataforma |

O segundo fator é um código de aplicativo autenticador (TOTP), cadastrado no primeiro acesso. Nenhuma das três formas permite dispensá-lo.

Se o diretório do fundo já exigir segundo fator, pedir outro código é redundante. Nesse caso, e somente com a concordância da área de segurança do fundo, remova o fluxo `segundo-fator-apos-sso` do campo "Post login flow" do provedor de identidade correspondente.

## Perfis

| Perfil | Consulta | Altera planos, patrocinadores e participantes | Altera a entidade |
| --- | --- | --- | --- |
| `administrador` | Sim | Sim | Sim |
| `gestor` | Sim | Sim | Não |
| `atendente` | Sim | Não | Não |

Quem não tem nenhum desses perfis consegue entrar, mas não acessa nenhum dado. A verificação é feita no backend a cada requisição. A restrição por plano e por patrocinador faz parte da fase 3.

No SSO, o perfil vem do grupo do usuário no diretório e é atualizado a cada login. Quem sai do grupo perde o perfil no login seguinte.

| Grupo no diretório | Perfil |
| --- | --- |
| `PLATAFORMA-ADMINISTRADOR` | `administrador` |
| `PLATAFORMA-GESTOR` | `gestor` |
| `PLATAFORMA-ATENDENTE` | `atendente` |

## Ligar o diretório de um fundo

O realm [`fundo-demonstracao`](../local/keycloak/fundo-demonstracao.json) é o modelo. Em cada fundo:

1. Escolha OpenID Connect ou SAML e remova o outro provedor de identidade.
2. Informe ao fundo o endereço de retorno: `https://<keycloak do fundo>/realms/<realm>/broker/<alias do provedor>/endpoint`.
3. Receba do fundo:
   - em OpenID Connect: o emissor, os endereços de autorização, token e chaves, o identificador do cliente e o segredo;
   - em SAML: o endereço dos metadados.
4. Peça que o diretório envie os grupos na declaração (ou atributo) `grupos`, além de nome, sobrenome e e-mail. Se o nome ou os valores forem outros, ajuste os mapeadores do provedor.
5. Mantenha a validação de assinatura ligada. Guarde o segredo do cliente no cofre de segredos do ambiente, nunca no repositório.
6. Teste a entrada de um usuário de cada grupo e a de um usuário sem grupo.

O modelo confia no e-mail enviado pelo diretório (`trustEmail`). Isso só é adequado porque o diretório pertence ao próprio fundo.

## Pontos a tratar antes de produção

- As requisições SAML do realm de demonstração não são assinadas; as respostas do diretório são assinadas e validadas. Se o diretório do fundo exigir requisições assinadas, ligue "Want AuthnRequests signed" e entregue a ele o certificado do realm.
- As senhas, os segredos e os endereços `localhost` dos arquivos em `local/` servem só para desenvolvimento.
