# Preparação do teste de intrusão

O teste precisa ser feito por uma empresa independente, em homologação e com dados fictícios. Este documento reúne o escopo sugerido, os controles existentes e as lacunas conhecidas, para que o tempo da equipe contratada seja gasto no que ainda não se sabe.

## Escopo sugerido

| Alvo | Foco |
| --- | --- |
| API (`/api`) | Acesso a dados de outro plano ou patrocinador, elevação de perfil, envio de arquivos na carga, limites de pesquisa |
| Interface web | Injeção de conteúdo, vazamento do token, política de segurança de conteúdo |
| Keycloak | Contorno do segundo fator, ligação com o diretório, redirecionamentos, sessão |
| Infraestrutura | Saída de um contêiner comprometido, permissões das contas de serviço, armazenamento, cofre |
| Cadeia de entrega | Implantação de imagem não assinada, permissões da esteira |

Fora do escopo, salvo acordo: negação de serviço, engenharia social e os serviços internos da AWS ou da Microsoft. Confira as regras de teste da nuvem usada antes de começar.

**O que entregar à equipe contratada:** acesso ao código, uma conta de teste por perfil, dois patrocinadores e dois planos com participantes fictícios, estes documentos e um contato para interromper o teste.

## Controles existentes

| Controle | Como foi verificado |
| --- | --- |
| Segundo fator em todas as formas de entrada | Login completo no cluster local |
| Bloqueio de senhas repetidamente erradas e senha de 14 ou mais caracteres | Configuração do realm; senha curta recusada em teste |
| Autorização no backend, com rotas novas fechadas por padrão | Testes automatizados |
| Restrição por plano e patrocinador | Testes automatizados |
| CPF e dados bancários cifrados e mascarados | Testes automatizados |
| Trilha que a aplicação não consegue alterar | Teste no banco original e no restaurado |
| Administração do Keycloak, métricas e verificação de saúde sem rota externa | Teste no cluster |
| Bloqueio de rede entre componentes | Teste no cluster |
| Contêineres sem privilégios e namespace no nível mais restrito | Teste no cluster |
| Imagem sem assinatura ou assinada por outra chave é recusada | Política avaliada com o Kyverno, fora do cluster |
| Só entram imagens do fornecedor e do Keycloak | Teste em cluster local |
| Imagens sem vulnerabilidades altas ou críticas com correção disponível | Verificação na esteira |
| Firewall de aplicação e limite por origem | Só configurados; dependem da nuvem |

## Lacunas conhecidas

Trate ou aceite formalmente cada item antes de contratar o teste.

| Lacuna | Risco | Encaminhamento |
| --- | --- | --- |
| Sem TLS entre o balanceador e os componentes | Leitura do tráfego por quem já estiver na rede do cluster | Certificados internos ou malha de serviço, a decidir com o fundo |
| O perfil `administrador` tem acesso total, sem aprovação de uma segunda pessoa | Abuso por conta privilegiada | Avaliar com o fundo a segregação de funções |
| O token de acesso vale até 5 minutos após a revogação | Uso breve depois do desligamento | Aceitável para a maioria dos casos; reduzir se o fundo exigir |
| Limite de requisições só no firewall da nuvem | Consultas em massa por um usuário autorizado | Limite por usuário na API e alerta de volume |
| A verificação de arquivos de carga não inclui antivírus | Baixo: o arquivo é lido como texto e não é devolvido a ninguém | Reavaliar quando houver envio de documentos |
| Regravação da base com uma chave nova ainda é manual | Troca lenta depois de um vazamento da chave | Automatizar antes da produção |
| A cópia da trilha é diária | Horas sem cópia imutável | O envio ao SIEM cobre o intervalo, se configurado |

## Critério de aceite

Pelo [cronograma](cronograma-etapa-1.md), o marco 4 exige que não reste falha crítica aberta. Sugere-se exigir também a correção das falhas altas, com novo teste, antes de receber dados reais.
