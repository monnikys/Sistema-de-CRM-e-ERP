# Arquitetura técnica da etapa 1: fundação SaaS para fundos de pensão

Criado em 14/12/2026.

## Resumo

Cada fundo de pensão recebe um ambiente dedicado e idêntico, gerado do mesmo código, que roda na nuvem do fornecedor ou na conta de nuvem do próprio fundo, em AWS ou Azure. As escolhas centrais são:

- **Monólito modular** no backend, em vez de microsserviços: uma única aplicação com módulos bem separados, mais simples de implantar, auditar e homologar em cada fundo.
- **Java 25 (LTS) com Spring Boot 4** como backend recomendado, React com TypeScript no frontend e PostgreSQL como banco.
- **Kubernetes gerenciado** (EKS na AWS, AKS no Azure) com Terraform e Helm, para que o mesmo pacote de implantação funcione nas duas nuvens e nas contas dos fundos.
- **Implantação por busca**: o ambiente do fundo busca as versões homologadas, sem acesso de entrada do fornecedor.
- **Keycloak** para autenticação e SSO com o diretório de cada fundo, independente da nuvem.
- **Chaves de criptografia por fundo** (AWS KMS ou Azure Key Vault), com opção de o próprio fundo controlá-las.

Os mapas de módulos e as decisões que levaram a este desenho estão no documento [Mapa de módulos](mapa-de-modulos.md).

## Visão geral

Cada fundo roda em um ambiente dedicado que busca versões homologadas.

```mermaid
flowchart TB
    usuarios["Usuários do fundo"]
    diretorio["Diretório do fundo"]
    legado["Sistema atual do fundo"]
    fornecedor["Fornecedor: versões assinadas"]
    subgraph ambiente["Ambiente dedicado do fundo (AWS ou Azure)"]
        entrada["Entrada e WAF"]
        keycloak["Keycloak: SSO e 2FA"]
        argo["Argo CD"]
        backend["Backend e jobs em lote (monólito modular)"]
        observabilidade["Observabilidade"]
        postgres[("PostgreSQL")]
        arquivos["Arquivos e auditoria"]
        chaves["Chaves do fundo"]
    end
    siem["SIEM do fundo"]
    usuarios --> entrada --> backend
    diretorio -- SSO --> keycloak --> backend
    legado -- integração --> backend
    fornecedor -- busca --> argo -- implanta --> backend
    backend --> postgres
    backend --> arquivos
    backend --> chaves
    backend --> observabilidade -- logs --> siem
```

O backend é o centro: recebe os usuários pela entrada, valida o login no Keycloak (ligado ao diretório do fundo), lê o sistema atual do fundo e grava em banco, arquivos e chaves que pertencem só a esse fundo. O Argo CD busca no repositório do fornecedor apenas as versões homologadas, e os logs de segurança seguem para o SIEM do fundo.

## Componentes

Todo ambiente de fundo tem os mesmos componentes. Os serviços de nuvem são gerenciados sempre que possível, para reduzir operação e facilitar a auditoria.

| Componente | Responsabilidade | AWS | Azure |
| --- | --- | --- | --- |
| Frontend web | Interface da equipe do fundo (React + TypeScript); depois, portal do participante | CloudFront + S3 | Front Door + Storage |
| Entrada e proteção | TLS, firewall de aplicação (WAF), limite de requisições | ALB + AWS WAF | Application Gateway + WAF |
| Backend (monólito modular) | Módulos: estrutura (entidade, plano, patrocinador), pessoas, acesso, auditoria, LGPD, integração | Contêiners no EKS | Contêiners no AKS |
| Processamento em lote | Importações, rotinas noturnas e, nas próximas etapas, contribuições e cotas | Jobs no mesmo cluster | Jobs no mesmo cluster |
| Identidade | Login, 2FA, SSO (SAML ou OpenID Connect) com o diretório do fundo | Keycloak no cluster | Keycloak no cluster |
| Banco de dados | Dados do fundo, criptografados com a chave do fundo | RDS for PostgreSQL | Azure Database for PostgreSQL |
| Arquivos | Importações, documentos, cópia imutável da trilha de auditoria | S3 com Object Lock | Blob Storage imutável |
| Mensageria | Eventos internos e integração assíncrona | Amazon SQS | Azure Service Bus |
| Chaves e segredos | Chave de criptografia do fundo, senhas e certificados | KMS + Secrets Manager | Key Vault |
| Observabilidade | Logs, métricas e rastreamento (OpenTelemetry); envio ao SIEM do fundo | CloudWatch | Azure Monitor |

No código, o acesso a fila, arquivos e chaves passa por uma camada de adaptadores, para que a mesma aplicação rode nas duas nuvens.

## Implantação por fundo

As duas opções de hospedagem usam o mesmo pacote e o mesmo processo; muda apenas quem é dono da conta de nuvem e quem opera o dia a dia.

| Aspecto | Nuvem do fornecedor | Conta de nuvem do fundo |
| --- | --- | --- |
| Dono da conta e da fatura de nuvem | Fornecedor (repassada no contrato) | Fundo |
| Quem opera | Fornecedor | Fornecedor, com acesso concedido e auditável, ou equipe do fundo |
| Chaves de criptografia | Por fundo, na conta do fornecedor, com opção de chave do fundo (BYOK) | Na conta do fundo, sob controle dele |
| Acesso do fornecedor | Equipe de operação com acesso nominal, 2FA e registro | Apenas por papéis temporários que o fundo libera e pode revogar |
| Rede até o sistema atual do fundo | VPN ou conexão privada | Rede interna do fundo |

### Ciclo de uma versão

1. A esteira de entrega do fornecedor compila, testa, verifica vulnerabilidades e assina as imagens de contêiner.
2. As imagens e o pacote Helm vão para um repositório de artefatos com versão fixa.
3. O ambiente de homologação do fundo recebe a versão e o fundo homologa.
4. Após a aprovação do fundo, o ambiente de produção busca a versão (Argo CD ou Flux dentro do cluster), dentro da janela de mudança combinada.

A infraestrutura de cada fundo (rede, cluster, banco, chaves) é criada por Terraform a partir de módulos comuns, com um conjunto de variáveis por fundo. Isso torna a criação de um novo fundo repetível e auditável.

## Segurança, auditoria e LGPD

A segurança é tratada em camadas, para que cada controle possa ser demonstrado na due diligence do fundo.

| Camada | Controle |
| --- | --- |
| Rede | Banco, fila e cluster sem acesso público; entrada apenas pelo WAF; tráfego interno com TLS |
| Identidade | SSO com o diretório do fundo; 2FA obrigatório para a equipe interna; sessões com expiração |
| Autorização | Perfis por função, restritos por plano e por patrocinador, verificados no backend em toda requisição |
| Dados | Criptografia em repouso com a chave do fundo; colunas sensíveis (CPF, dados bancários) com criptografia adicional e mascaramento na tela |
| Auditoria | Registro de toda leitura e alteração de dado pessoal ou financeiro (quem, o quê, quando, de onde), gravado em tabela somente de inserção e copiado para armazenamento imutável |
| Monitoramento | Logs de segurança enviados ao SIEM do fundo; alertas de acesso anômalo |
| Ciclo de desenvolvimento | Revisão de código obrigatória, análise estática e de dependências na esteira de entrega, imagens assinadas, teste de intrusão independente antes de cada grande versão |
| Continuidade | Backup automático com retenção definida, réplica em outra zona de disponibilidade, teste periódico de restauração |

Para a LGPD, o módulo de privacidade mantém o inventário de dados por finalidade e base legal, gera o relatório de dados de um titular e registra os pedidos de titulares. Como a maior parte dos dados é mantida por obrigação legal e regulatória, a anonimização segue os prazos de guarda definidos pelo fundo. As metas de RPO e RTO e os prazos de retenção devem ser acordados com cada fundo.

## Integração com o sistema atual do fundo

Na etapa 1, o sistema atual do fundo continua sendo a fonte oficial de participantes, planos e contribuições. O SaaS lê esses dados e, nas etapas seguintes, devolve o que produzir (por exemplo, atualizações cadastrais feitas no atendimento).

| Forma de integração | Quando usar |
| --- | --- |
| API REST do sistema atual | Quando o sistema do fundo oferece API; preferida, pois permite sincronização frequente |
| Troca de arquivos (SFTP ou armazenamento em nuvem) | Sistemas sem API; carga inicial e sincronizações diárias em CSV, TXT posicional ou XML |
| Leitura de réplica do banco | Último recurso, apenas com autorização expressa do fundo e acesso somente leitura |

O módulo de integração tem três partes: conectores por fundo (configuráveis, sem alterar o núcleo), um mapeamento entre o formato do fundo e o modelo interno, e um painel de cargas com erros, rejeições e reprocessamento. Toda carga fica registrada na trilha de auditoria. Os sistemas e formatos usados pelo fundo piloto definem quais conectores são construídos primeiro.

## Backend: Java/Spring ou .NET

A recomendação é Java 25 (LTS) com Spring Boot 4. As duas plataformas são maduras, rápidas e adequadas; o que desempata é a neutralidade entre AWS e Azure, o processamento em lote e a familiaridade das equipes de TI do setor financeiro.

| Critério | Java 25 + Spring Boot 4 | .NET 10 (LTS) + ASP.NET Core |
| --- | --- | --- |
| Neutralidade entre AWS e Azure | Igualmente bem suportado nas duas nuvens | Muito bem suportado nas duas, com integração mais profunda no Azure |
| Processamento em lote (contribuições, cotas, folha de benefícios) | Spring Batch: framework maduro, com reinício, particionamento e controle de execução | Sem framework de lote equivalente consolidado; exige montar com bibliotecas avulsas |
| Segurança e SSO | Spring Security com suporte completo a OAuth2, OIDC e SAML | ASP.NET Core Identity e bibliotecas Microsoft, excelentes com Entra ID |
| Contratação no Brasil | Grande oferta de profissionais, especialmente em bancos e seguradoras | Grande oferta de profissionais, forte em empresas que usam Microsoft |
| Familiaridade das equipes de TI dos fundos e do mercado financeiro | Alta; plataforma comum em bancos e instituições financeiras | Alta em ambientes Microsoft |
| Produtividade da linguagem | Boa; Java moderno reduziu a verbosidade | Muito boa; C# é expressivo e o ferramental é excelente |
| Desempenho e consumo de memória | Bom; pode ser otimizado com imagens nativas | Muito bom por padrão |

Quando .NET seria a melhor escolha: se a equipe contratada já domina .NET, ou se os primeiros fundos forem majoritariamente Azure e Microsoft. Nesse caso, a arquitetura deste documento continua válida sem mudanças, pois nenhum componente depende da linguagem do backend.

## Decisões em aberto e próximos passos

- [ ] Confirmar Java/Spring como backend, ou optar por .NET se a equipe disponível for .NET.
- [ ] Definir metas de RPO, RTO e disponibilidade (SLA) a oferecer aos fundos.
- [ ] Validar com o fundo piloto os formatos de integração do sistema atual dele.
- [ ] Definir orçamento, prazo e equipe; este documento serve de base para a estimativa.
- [ ] Iniciar o planejamento das certificações ISO/IEC 27001 e SOC 2.

O próximo passo sugerido é o cronograma da etapa 1, com a estimativa de equipe por entrega.
