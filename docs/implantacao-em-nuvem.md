# Implantação em nuvem

Passo a passo para criar o ambiente dedicado de um fundo, na conta do fornecedor ou na do próprio fundo.

> **Situação:** tudo o que está descrito foi escrito e testado sem conta de nuvem. O pacote Helm funciona em um cluster local; o Terraform foi validado com provedores simulados. Falta a primeira aplicação real, em homologação.

## Como uma versão chega ao fundo

```mermaid
flowchart LR
    main["main"] -- etiqueta --> esteira["Esteira: testa, verifica e assina"]
    esteira --> registro["Registro de versões"]
    subgraph fundo["Ambiente do fundo"]
        argo["Argo CD"] --> kyverno["Conferência da assinatura"] --> plataforma["Plataforma"]
    end
    registro -- busca --> argo
    config["Repositório de configuração do fundo"] -- versão aprovada --> argo
```

O ambiente do fundo busca as versões; o fornecedor não tem acesso de entrada. A versão de cada ambiente é uma linha no repositório de configuração (`targetRevision`), e a aprovação do fundo é a revisão dessa mudança.

- **Homologação:** aplicada assim que a mudança entra no repositório.
- **Produção:** aplicada na janela combinada, por padrão aos sábados, das 22h às 2h, no horário de Brasília.

## O que é preciso ter

| Item | Responsável |
| --- | --- |
| Conta AWS ou assinatura do Azure, exclusiva para a plataforma | Fornecedor ou fundo |
| Dois endereços DNS (plataforma e identidade) e quem os configure | Fundo |
| Faixa de rede sem conflito com a rede interna | Fundo |
| Par de chaves das cópias, gerado com `age-keygen` | Fundo; a chave privada fica só com ele |
| Dados do diretório corporativo ([Identidade e SSO](identidade-e-sso.md)) | Fundo |
| Prazos de retenção das cópias e da trilha | Fundo |
| Chave de assinatura das versões ([Implantação](../implantacao/LEIAME.md)) | Fornecedor |

## Conta do próprio fundo

**AWS.** O fundo aplica `infra/terraform/aws/acesso-fornecedor` na conta dele. Isso cria um papel que só o papel indicado do fornecedor pode assumir, com um identificador combinado e até a data escolhida. O uso fica registrado no CloudTrail do fundo, que encerra o acesso apagando o papel. A equipe do fornecedor deve exigir segundo fator para usar o próprio papel.

**Azure.** O fundo convida a equipe do fornecedor como contas externas e concede, pelo Privileged Identity Management, os papéis Contributor e Role Based Access Control Administrator, com aprovação e prazo, só na assinatura da plataforma.

Nos dois casos, a permissão de implantação é ampla. Por isso a conta deve ser exclusiva da plataforma e, terminada a implantação, o acesso deve ser reduzido a leitura ou encerrado.

## Passo a passo

1. **Infraestrutura.** Aplique o [Terraform](../infra/terraform/LEIAME.md) da nuvem escolhida e guarde a saída `valores_helm`.
2. **Certificado.** Na AWS, crie os registros da saída `validacao_do_certificado`. No Azure, importe o certificado no Key Vault.
3. **Repositório de configuração.** Copie `implantacao/fundos/exemplo-aws` ou `exemplo-azure` para um repositório do fundo. Substitua `infraestrutura.yaml`, ajuste `valores.yaml` e troque o endereço do repositório em `aplicacao.yaml` e em `implantacao/argocd/projeto.yaml`.
4. **Argo CD.** No cluster:

   ```bash
   helm install argocd argo-cd --repo https://argoproj.github.io/argo-helm \
     --version 10.20.13 -n argocd --create-namespace --wait
   kubectl apply -f implantacao/argocd/registros.yaml -f implantacao/argocd/projeto.yaml
   kubectl apply -f implantacao/argocd/complementos/projeto.yaml
   # Só na AWS, antes de qualquer outro componente:
   kubectl apply -f implantacao/argocd/complementos/aws/
   # Só no Azure, com o identificador da saída "identidade_do_balanceador":
   kubectl apply -f implantacao/argocd/complementos/azure/
   kubectl apply -f implantacao/argocd/complementos/comum/segredos-externos.yaml \
     -f implantacao/argocd/complementos/comum/verificador-de-imagens.yaml
   ```

   Quando o verificador estiver pronto, aplique `complementos/comum/politica-de-imagens.yaml`, já com a chave pública do fornecedor.
5. **Plataforma.** Aplique o `aplicacao.yaml` do ambiente.
6. **DNS.** Aponte os dois endereços para o balanceador (`kubectl -n plataforma get ingress` na AWS; saída `endereco_do_balanceador` no Azure).
7. **Keycloak.** Crie a conta nominal de administração, apague a temporária e ligue o diretório do fundo.
8. **Conferência.** Repita em homologação o teste do marco 2, execute uma restauração ([Continuidade](continuidade-e-restauracao.md)) e confira se os logs chegam ao SIEM.

Se o registro de versões for privado, informe a credencial nos três pontos que o acessam: `registros.yaml` (Argo CD), `imagens.credenciais` (pacote) e `credentials.secrets` (política de imagens).

## Diferenças em relação à arquitetura

- **Interface web no cluster.** A [arquitetura](arquitetura-etapa-1.md) previa CloudFront com S3 e Front Door com Storage. A interface é servida pelo próprio cluster, atrás do mesmo firewall, para que o pacote seja idêntico nas duas nuvens e a versão da interface acompanhe sempre a da API.
- **Tráfego interno sem TLS entre balanceador e componentes.** O TLS termina no balanceador; dali até os componentes, o tráfego fica na rede privada, sem criptografia própria. O acesso ao banco usa TLS. Está registrado como pendência em [Preparação do teste de intrusão](preparacao-teste-de-intrusao.md).
- **Mensageria.** Ainda não há fila: nenhum módulo da etapa 1 depende dela.
