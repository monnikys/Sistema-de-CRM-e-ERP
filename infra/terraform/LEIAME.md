# Infraestrutura (Terraform)

Módulos de infraestrutura de cada ambiente dedicado de fundo.

- `comum/`: módulos compartilhados entre as nuvens (convenções de nomes, etiquetas, variáveis por fundo).
- `aws/`: rede, EKS, RDS for PostgreSQL, KMS e Secrets Manager.
- `azure/`: rede, AKS, Azure Database for PostgreSQL e Key Vault.

Cada fundo terá um conjunto próprio de variáveis. Arquivos de variáveis reais (`*.tfvars`) não são versionados; use `*.exemplo.tfvars` como modelo.

Conteúdo previsto para a fase 1 (AWS) e a fase 4 (Azure) do [cronograma](../../docs/cronograma-etapa-1.md).
