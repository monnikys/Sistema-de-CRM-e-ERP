# Continuidade e restauração

Como os dados são copiados e como recuperar o ambiente.

## Proteções

| Proteção | Cobre | Retenção padrão |
| --- | --- | --- |
| Réplica em outra zona | Queda de uma zona ou do servidor, com troca automática | Não se aplica |
| Cópia contínua do serviço gerenciado | Erro de operação ou corrupção; volta a qualquer instante do período | 35 dias |
| Cópia diária cifrada, em armazenamento imutável | Perda ou comprometimento do serviço de banco | 35 dias protegida, descarte após 400 |
| Cópia diária da trilha de auditoria, em armazenamento imutável | Adulteração da trilha por quem administra o banco | 5 anos protegida, sem descarte automático |

As cópias diárias são cifradas com a chave pública do fundo antes de sair do cluster. O ambiente não consegue lê-las, e só quem tem a chave privada consegue restaurá-las.

**Sem a chave privada `age`, as cópias diárias não podem ser abertas. Sem o segredo `criptografia`, os CPFs e dados bancários restaurados ficam ilegíveis.** Guarde os dois fora da nuvem, em lugares separados, e confira o acesso a eles em cada teste.

A cópia da trilha cobre dias fechados, em UTC. Até a cópia do dia, um registro recente está protegido pelo gatilho do banco e pelo envio ao SIEM.

## Metas

RPO e RTO precisam ser acordados com cada fundo e medidos em homologação com o volume real. Até lá, use estas referências do desenho, que ainda não foram medidas em nuvem:

- **Cópia contínua:** perda de poucos minutos de dados.
- **Cópia diária:** perda de até 24 horas.

## Restaurar pela cópia contínua

Use este caminho sempre que o serviço de banco estiver disponível.

1. Restaure para um **novo** servidor, no instante escolhido:

   ```bash
   # AWS
   aws rds restore-db-instance-to-point-in-time --source-db-instance-identifier exemplo-prd \
     --target-db-instance-identifier exemplo-prd-r1 --restore-time 2027-01-15T13:00:00Z \
     --db-subnet-group-name exemplo-prd --vpc-security-group-ids <grupo do banco> \
     --db-parameter-group-name exemplo-prd-pg18 --multi-az
   ```

   ```bash
   # Azure
   az postgres flexible-server restore --resource-group exemplo-prd --name exemplo-prd-r1 \
     --source-server exemplo-prd-abc12 --restore-time 2027-01-15T13:00:00Z
   ```

2. Confira os dados no novo servidor.
3. Aponte `banco.endereco` para ele no repositório de configuração e sincronize.
4. Traga o novo servidor para o Terraform (`terraform import`) e retire o antigo quando não for mais necessário.

## Restaurar pela cópia diária

Precisa da chave privada do fundo, usada só durante a restauração.

1. Em um pod temporário com a imagem `ferramentas`, com as variáveis `PGHOST`, `PGUSER` e `PGPASSWORD` do administrador, as `RCLONE_CONFIG_COPIAS_*` da tarefa `copia-do-banco` e a chave privada em arquivo:

   ```bash
   DESTINO=copias:<balde das cópias> /ferramentas/restaurar-banco.sh \
     2027/01/sistema_crm_erp-20270115T050000Z.dump.age sistema_crm_erp_r1 proprietario /caminho/da/chave
   ```

   O programa confere a integridade do arquivo, recusa gravar sobre um banco existente e verifica se a proteção da trilha voltou. Em um servidor novo, execute antes `preparar-banco.sh`, que cria os usuários.
2. Repita para o banco `keycloak`, com o dono `keycloak`, se necessário.
3. Troque `banco.nome` (e `banco.nomeKeycloak`) no repositório de configuração e sincronize. A tarefa de preparação libera o acesso dos usuários ao banco novo.
4. Apague o pod temporário e a cópia da chave privada.

## Testes

| Teste | Frequência | Onde |
| --- | --- | --- |
| Cópia, restauração, comparação linha a linha e troca para o banco restaurado | A cada envio ao repositório | Esteira, em cluster local, com dados fictícios |
| Restauração das duas formas, com medição do tempo | Antes da entrada em produção e a cada semestre (sugestão) | Homologação do fundo |

O primeiro foi executado com sucesso em 24/12/2026, com uma base mínima. Ele comprova o procedimento, não o tempo de recuperação.

## Alertas a configurar

Crie, na ferramenta de monitoramento do fundo, alertas para falha das tarefas `copia-do-banco` e `copia-da-trilha` e para a ausência de uma nova cópia em 26 horas.
