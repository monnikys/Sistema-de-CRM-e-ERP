# Cronograma da etapa 1: fundação SaaS para fundos de pensão

Criado em 14/12/2026.

## Resumo

A etapa 1 leva cerca de 16 semanas (8 sprints de 2 semanas), com uma equipe de 6 pessoas em tempo integral e 3 em tempo parcial. Ela termina com um ambiente dedicado completo, pronto para a homologação de um fundo piloto. Esta é uma estimativa inicial, sem data de início definida: as semanas são contadas a partir do início do projeto e devem ser revistas quando orçamento e equipe forem confirmados.

São quatro marcos, um ao fim de cada fase:

1. **Semana 4**: base pronta, com esteira de entrega e infraestrutura na AWS.
2. **Semana 8**: login com SSO e 2FA, e estrutura de entidade, plano e patrocinador funcionando em homologação.
3. **Semana 12**: perfis, auditoria, LGPD e importação de participantes concluídos.
4. **Semana 16**: paridade no Azure, implantação na conta do fundo e teste de intrusão aprovado.

As certificações ISO/IEC 27001 e SOC 2 começam em paralelo e se estendem além da etapa 1.

## Linha do tempo

A etapa 1 leva 16 semanas, em quatro fases com um marco cada.

```mermaid
gantt
    title Etapa 1 (semanas a partir do início do projeto)
    dateFormat X
    axisFormat %s
    section Fases
    1. Fundação técnica          :f1, 0, 4
    2. Identidade e estrutura    :f2, 4, 8
    3. Acesso, auditoria e LGPD  :f3, 8, 12
    4. Paridade e prontidão      :f4, 12, 16
    section Marcos
    Marco 1 - entrega automática      :milestone, 4, 0
    Marco 2 - fundo de teste com SSO  :milestone, 8, 0
    Marco 3 - auditoria e LGPD        :milestone, 12, 0
    Marco 4 - pronto para o piloto    :milestone, 16, 0
    section Paralelo
    Certificações ISO/IEC 27001 e SOC 2 :c1, 0, 16
```

Cada fase termina em um marco verificável; o marco 4 libera a homologação com o fundo piloto.

## Fases

| Fase | Entregas | Critério do marco |
| --- | --- | --- |
| 1. Fundação técnica | Padrões do repositório; esteira de entrega (compilação, testes, análise de código e dependências, assinatura de imagens); Terraform da AWS (rede, EKS, PostgreSQL, KMS); esqueleto do backend Spring Boot e do frontend React; ambientes de desenvolvimento e homologação | Uma alteração no código chega sozinha à homologação na AWS, com testes e verificações aprovados |
| 2. Identidade e estrutura | Keycloak com SSO (SAML e OpenID Connect) e 2FA; cadastros de entidade, plano (CNPB, modalidade BD/CD/CV, regulamento com vigência), patrocinador e participante básico | Fundo de teste com um plano BD e um CD cadastrados, acessado por SSO em homologação |
| 3. Acesso, auditoria e LGPD | Perfis restritos por plano e patrocinador; trilha de auditoria imutável; módulo de LGPD; criptografia e mascaramento de CPF e dados bancários; importação de arquivos com painel de cargas; observabilidade e envio ao SIEM | RH de um patrocinador vê só seus empregados; toda consulta a CPF gera registro; arquivo de participantes de teste importado |
| 4. Paridade e prontidão | Terraform do Azure (AKS, PostgreSQL, Key Vault); implantação na conta de nuvem do fundo; Argo CD com homologação pelo fundo; backup e restauração testados; teste de intrusão independente e correções; pacote de due diligence | Mesmo pacote implantado na AWS e no Azure; teste de intrusão sem falhas críticas abertas |

### Situação em 24/12/2026

| Fase | Pronto no repositório | Pendente |
| --- | --- | --- |
| 1. Fundação técnica | Padrões, backend, frontend, ambiente local, esteira de integração, Terraform da AWS testado com o provedor simulado, esteira de publicação com análise de vulnerabilidades e assinatura | Chave de assinatura (a criar pelo responsável); aplicar o Terraform e criar os ambientes, o que depende de uma conta na AWS |
| 2. Identidade e estrutura | SSO por SAML e OpenID Connect, 2FA e cadastros, testados no ambiente local com um diretório simulado, um plano BD e um CD | Repetir o teste do marco 2 em homologação, quando o ambiente existir |
| 3. Acesso, auditoria e LGPD | Perfis restritos por plano e patrocinador, trilha de auditoria e sua cópia diária, inventário, relatório e pedidos de titulares, criptografia e mascaramento, importação com painel de cargas, logs para o SIEM e telemetria; critérios do marco 3 verificados no ambiente local | Ligação com um SIEM real (depende do ambiente em nuvem); anonimização e descarte por prazo de guarda (dependem dos prazos do fundo) |
| 4. Paridade e prontidão | Terraform do Azure testado com o provedor simulado; pacote Helm único, testado em cluster local; acesso temporário do fornecedor à conta AWS do fundo; configuração do Argo CD; cópia e restauração testadas em cluster local; preparação do teste de intrusão; índice de due diligence | Implantar de fato na AWS e no Azure; medir a restauração com volume real; contratar o teste de intrusão; documentos organizacionais da due diligence |

O marco 4 **não** foi atingido: ele exige a implantação nas duas nuvens e o teste de intrusão.

Enquanto não houver ambiente de homologação com chaves próprias, a plataforma só deve receber dados fictícios.

## Equipe sugerida

| Papel | Dedicação | Responsabilidade principal |
| --- | --- | --- |
| Líder técnico e arquiteto | Integral | Padrões, decisões técnicas, revisão de código |
| Desenvolvedor backend Java (2) | Integral | Módulos do monólito, segurança, integração |
| Desenvolvedor frontend React | Integral | Interface da equipe do fundo |
| Engenheiro de nuvem e DevOps | Integral | Terraform, Kubernetes, esteira de entrega, observabilidade |
| Analista de qualidade | Integral | Testes automatizados e de segurança funcional |
| Especialista em segurança da informação | Parcial | Políticas, due diligence, acompanhamento do teste de intrusão |
| Responsável de produto com experiência em EFPC | Parcial | Regras de negócio, prioridades, relação com o fundo piloto |
| Consultor jurídico de LGPD e previdência | Parcial | Bases legais, contratos, exigências da Previc |

## Premissas e riscos

O prazo de 16 semanas depende das premissas abaixo; cada risco listado pode alongar o cronograma.

- **Premissa**: equipe completa desde a semana 1, com experiência em Java, Kubernetes e nuvem.
- **Premissa**: contas de nuvem de desenvolvimento na AWS e no Azure disponíveis no início.
- **Risco**: sem fundo piloto, as regras de estrutura e os formatos de integração ficam sem validação. Mitigação: buscar o piloto até a semana 6.
- **Risco**: o teste de intrusão pode revelar falhas que exijam mais de duas semanas de correção. Mitigação: análise de segurança contínua na esteira desde a fase 1.
- **Risco**: a implantação na conta do fundo depende de liberações da equipe de TI dele. Mitigação: simular com uma conta separada até haver um fundo real.
- **Risco**: com equipe menor, o prazo cresce de forma proporcional. Com 3 pessoas em tempo integral, a estimativa passa de 16 para cerca de 28 a 32 semanas.

## Início do código

O primeiro passo da fase 1 é criar no repositório o esqueleto do projeto, em um único repositório com todas as partes. Código, nomes de domínio e comentários ficam em português.

```text
backend/                Java 25, Spring Boot 4, Maven, Spring Modulith
  estrutura/            entidade, plano, patrocinador
  pessoas/              participantes e dependentes
  acesso/               perfis e permissões
  auditoria/            trilha de auditoria
  privacidade/          LGPD
  integracao/           importação e conectores
frontend/               React, TypeScript, Vite
infra/terraform/        módulos comuns, aws/, azure/
implantacao/helm/       pacote de implantação no Kubernetes
local/                  Docker Compose com PostgreSQL e Keycloak
.github/workflows/      esteira de entrega
docs/                   documentação
```

Primeiros commits propostos:

1. Estrutura de pastas e guia de contribuição (padrões de código, mensagens de commit e nomes em português).
2. Backend com os seis módulos vazios, verificação de saúde e teste que impede dependências indevidas entre módulos (Spring Modulith).
3. Ambiente local com PostgreSQL e Keycloak via Docker Compose.
4. Frontend com tela inicial e login integrado ao Keycloak local.
5. Esteira de entrega no GitHub Actions: compilação, testes e análise de dependências a cada envio.

O pacote Java usará o nome provisório `br.com.sistemacrmerp`, que pode ser trocado quando houver nome comercial.
