# Pacote de implantação (Helm)

Pacote único, usado na AWS e no Azure, na nuvem do fornecedor ou na conta do fundo. As diferenças ficam em dois arquivos por ambiente: `infraestrutura.yaml`, gerado pelo Terraform, e `valores.yaml`, com as escolhas do fundo. Todas as opções estão comentadas em [`values.yaml`](plataforma/values.yaml).

## O que é instalado

| Componente | Observações |
| --- | --- |
| `backend` | API. Não recebe a senha do dono das tabelas |
| `frontend` | Interface web, configurada na inicialização com o endereço do Keycloak do fundo |
| `identidade` | Keycloak, com o realm do fundo criado na primeira inicialização |
| `preparacao-do-banco` e `migracao` | Tarefas executadas a cada versão, antes dos demais componentes |
| `copia-do-banco` e `copia-da-trilha` | Tarefas diárias (veja [Continuidade e restauração](../../docs/continuidade-e-restauracao.md)) |
| Entrada | `Ingress` na AWS, `Gateway` no Azure |
| Políticas de rede | Tudo é bloqueado, exceto as ligações necessárias |

Só são expostas a interface, a API e as páginas do realm do fundo. O console e o realm de administração do Keycloak não têm rota de entrada.

## Segredos

Cada segredo é um JSON no cofre da nuvem. O Terraform cria todos, exceto o do diretório do fundo e, no Azure, o certificado de entrada.

| Segredo | Campos |
| --- | --- |
| `administrador-banco` | `username`, `password` |
| `banco` | `proprietario`, `aplicacao`, `keycloak`, `copia` |
| `criptografia` | `APLICACAO_CRIPTOGRAFIA_CHAVEATUAL`, `APLICACAO_CRIPTOGRAFIA_CHAVES_<NOME>`, `APLICACAO_CRIPTOGRAFIA_CHAVEINDICE` |
| `identidade` | `administrador` (primeiro acesso ao Keycloak), `diretorio` (segredo do cliente OpenID Connect do fundo) |

Depois de mudar um segredo no cofre, espere a atualização (até uma hora) e reinicie os componentes. Para novas senhas do banco, a tarefa `preparacao-do-banco` precisa ser executada antes: apague-a e sincronize a aplicação no Argo CD.

## Realm do fundo

`arquivos/realm.json` é gerado do realm de demonstração, para que perfis e fluxos tenham uma origem só. Depois de mudar `local/keycloak/fundo-demonstracao.json`, execute `implantacao/testes/gerar-realm.py`.

O Keycloak só importa o realm se ele ainda não existir. Em ambientes já criados, faça a alteração também no Keycloak.

## Administração do Keycloak

Como o console não é exposto, a administração é feita de dentro do cluster:

```bash
kubectl -n plataforma exec -it deployment/identidade -- bash
/opt/keycloak/bin/kcadm.sh config credentials --config /tmp/kcadm.config \
  --server http://localhost:8080 --realm master --user implantacao
```

No primeiro acesso, crie uma conta nominal de administração e apague a conta temporária `implantacao`.

## Certificados do banco

A conexão usa TLS e confere o nome do servidor. As autoridades aceitas estão em `plataforma/arquivos/certificados`: `aws-sa-east-1.pem` (do [repositório da AWS](https://truststore.pki.rds.amazonaws.com/sa-east-1/sa-east-1-bundle.pem)) e `azure.pem` (raízes indicadas pela [documentação do Azure](https://learn.microsoft.com/azure/postgresql/flexible-server/security-tls)). Outra região da AWS precisa do arquivo correspondente.
