# Auditoria, criptografia e LGPD

Descreve como a plataforma registra acessos, protege dados sensíveis e apoia o encarregado pelo tratamento de dados.

## Trilha de auditoria

Cada registro traz data e hora, usuário, endereço de origem, operação, recurso, pessoas envolvidas e detalhes.

| O que é registrado | Detalhes gravados |
| --- | --- |
| Pesquisa e abertura de participante | Se a pesquisa foi por CPF, nome ou sem filtro, e quais pessoas apareceram |
| Inclusão e alteração de participante, inscrição e dados bancários | Nomes dos campos alterados, nunca os valores |
| Consulta e alteração de oportunidades, contatos e propostas de adesão | Etapas, situações e nomes dos campos; a oportunidade identifica a pessoa que ainda não é participante |
| Consulta e alteração de atendimentos | Tipo de andamento, situação e resultado, nunca o texto; o atendimento identifica a pessoa sem cadastro |
| Alteração de entidade, planos, patrocinadores, assuntos de atendimento, inventário e autorizações | Valores anteriores e novos, pois não são dados de participantes |
| Emissão do relatório do titular e pedidos de titulares | Pessoa e situação do pedido |
| Cargas de participantes | A carga e cada pessoa incluída ou alterada, em nome de quem enviou o arquivo |
| Acessos negados | Operação tentada, inclusive a abertura de participante fora do escopo do usuário |
| Consulta à própria trilha | Filtros usados |

O registro é gravado na mesma transação da operação: se ele falhar, a operação também falha. O login é registrado pelo Keycloak, e não nesta trilha.

### Proteção contra alteração

1. Não existe rota da API para alterar ou apagar registros.
2. Um gatilho no banco recusa `UPDATE`, `DELETE` e `TRUNCATE` na tabela.
3. A aplicação usa um usuário de banco que só pode consultar e inserir nessa tabela e que não consegue remover o gatilho. Para isso, configure o usuário das migrações separado (`BANCO_MIGRACAO_USUARIO`).

Quem administra o banco como dono das tabelas ainda poderia remover o gatilho. Por isso, a cópia externa no SIEM faz parte do controle. Uma tarefa diária também copia a trilha, cifrada, para um armazenamento imutável ([Continuidade e restauração](continuidade-e-restauracao.md)); ela foi testada localmente e passa a valer quando houver ambiente em nuvem.

### Envio ao SIEM

Com `LOGS_FORMATO=ecs`, a aplicação escreve os logs em JSON na saída padrão, no formato Elastic Common Schema. Depois de cada operação confirmada, o registro também sai no log `auditoria`, com os campos `auditoria.*`. O coletor do ambiente deve encaminhar esses eventos ao SIEM do fundo. O banco continua sendo a fonte oficial: se a aplicação cair logo depois da gravação, um evento pode não chegar ao log.

Métricas e rastreamento seguem o padrão OpenTelemetry e são ligados com `TELEMETRIA_ATIVA=true`.

## Criptografia

O CPF, a agência e a conta são cifrados pela aplicação com AES-256-GCM antes de chegar ao banco. O código do banco não é cifrado. Nas telas, esses dados aparecem mascarados, exceto no relatório do titular.

A pesquisa por CPF usa um índice calculado com HMAC-SHA-256 e uma chave separada. Quem tiver essa chave consegue testar CPFs um a um; proteja-a como as demais.

| Variável | Conteúdo |
| --- | --- |
| `APLICACAO_CRIPTOGRAFIA_CHAVES_<NOME>` | Chave de dados, com 32 bytes em Base64 |
| `APLICACAO_CRIPTOGRAFIA_CHAVEATUAL` | Nome, em minúsculas, da chave usada nas gravações |
| `APLICACAO_CRIPTOGRAFIA_CHAVEINDICE` | Chave do índice, com 32 bytes em Base64, diferente das demais |

- Gere cada chave com `openssl rand -base64 32` e guarde-a no cofre de segredos do ambiente. Sem as chaves, a aplicação não inicia; **se elas forem perdidas, os dados cifrados não podem ser recuperados**.
- Para trocar a chave de dados, inclua a nova, aponte `CHAVEATUAL` para ela e mantenha a antiga. Cada cadastro passa a usar a nova quando o CPF ou os dados bancários são regravados. A regravação de toda a base ainda não está automatizada.
- A chave do índice não pode ser trocada sem recalcular o índice de todos os CPFs.
- Em nuvem, o Terraform gera essas chaves e as guarda no Secrets Manager ou no Key Vault; na AWS, o segredo é cifrado com a chave do fundo no KMS. A aplicação recebe as chaves na inicialização e não chama o KMS a cada operação.

## LGPD

A tela Privacidade é usada pelo encarregado e pelo administrador.

- **Inventário de tratamentos**: finalidade, dados, origem, base legal, compartilhamento e prazo de guarda. A plataforma não traz um inventário pronto: o conteúdo deve ser definido por cada fundo com o encarregado e o jurídico. Os itens do ambiente local são exemplos.
- **Relatório do titular**: reúne os dados completos de uma pessoa, os [processos de adesão](adesao.md) com o CPF dela, os [atendimentos](atendimento.md) e o inventário, para impressão ou PDF. Confirme a identidade do titular antes de entregá-lo.
- **Pedidos de titulares**: registro, andamento e resposta dos pedidos do [art. 18 da LGPD](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709.htm). O prazo mostrado é de 15 dias a partir do pedido. A lei fixa esse prazo para a declaração completa (art. 19, II); a plataforma o aplica a todos os tipos como referência interna, a ser validada pelo jurídico.

### O que ainda não existe

- **Anonimização e eliminação**: dependem dos prazos de guarda definidos por cada fundo. Um pedido desse tipo pode ser registrado e respondido, mas a plataforma não altera os dados sozinha.
- **Descarte da trilha de auditoria** ao fim do prazo de retenção: a definir com cada fundo.
- **Descarte das linhas rejeitadas de cargas**: elas ficam cifradas no banco para reprocessamento, sem prazo de expiração.
