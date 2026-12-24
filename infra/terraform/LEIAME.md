# Infraestrutura (Terraform)

Cria o ambiente dedicado de um fundo, na AWS ou no Azure. Cada ambiente (homologação ou produção) é uma aplicação separada, com variáveis e estado próprios.

| Pasta | Conteúdo |
| --- | --- |
| `comum/nomes` | Convenção de nomes e etiquetas |
| `aws` | Rede, EKS, RDS for PostgreSQL, KMS, Secrets Manager, S3 imutável, WAF e CloudWatch |
| `aws/estado` | Balde do estado do Terraform, criado uma vez por conta |
| `aws/acesso-fornecedor` | Papel temporário, aplicado pelo fundo quando a conta é dele |
| `azure` | Rede, AKS, Azure Database for PostgreSQL, Key Vault, armazenamento imutável, Application Gateway for Containers com WAF e Azure Monitor |

> **Custo:** aplicar estes módulos cria recursos pagos. Faça antes uma estimativa na calculadora da nuvem escolhida.

## Testar sem conta de nuvem

```bash
cd infra/terraform/aws        # ou azure
terraform init -backend=false
terraform validate
terraform test -test-directory=testes
```

Os testes simulam o provedor: conferem a configuração, mas não provam que a nuvem aceita cada recurso. A primeira aplicação real deve ser em homologação.

## Aplicar

1. Copie `exemplo.exemplo.tfvars` para `<fundo>-<ambiente>.tfvars` e preencha. O Git ignora esse arquivo.
2. Crie `<fundo>-<ambiente>.tfbackend` com o local do estado:

   ```hcl
   # AWS
   bucket = "estado-terraform-111122223333"
   key    = "exemplo-homologacao.tfstate"
   region = "sa-east-1"
   ```

   ```hcl
   # Azure
   resource_group_name  = "estado-terraform"
   storage_account_name = "estadoexemplo"
   container_name       = "estado"
   key                  = "exemplo-homologacao.tfstate"
   ```

3. Execute:

   ```bash
   terraform init -backend-config=exemplo-homologacao.tfbackend
   terraform plan -var-file=exemplo-homologacao.tfvars -out=plano
   terraform apply plano
   terraform output -raw valores_helm > infraestrutura.yaml
   ```

O arquivo `infraestrutura.yaml` liga a infraestrutura ao [pacote Helm](../../implantacao/helm/LEIAME.md).

## Decisões

- **Segredos fora do estado.** Senhas e chaves são geradas como valores efêmeros e gravadas direto no cofre.
- **Dados no Brasil.** As regiões padrão são `sa-east-1` e `brazilsouth`. Na AWS, a cópia em outra região só existe se `copias.regiao_de_recuperacao` for informada.
- **Chave por fundo.** Na AWS, o fundo pode trazer a própria chave em `chave_do_fundo`. No Azure, a chave é criada no cofre do ambiente.
- **Retenção reversível por padrão.** As cópias já ficam protegidas contra alteração, mas a retenção só se torna irrevogável com `modo = "COMPLIANCE"` (AWS) ou `travada = true` (Azure). Ative depois que o fundo confirmar os prazos.
- **Recursos protegidos.** Banco, cofre e baldes recusam a exclusão pelo Terraform.

## Diferenças entre as nuvens

| Item | AWS | Azure |
| --- | --- | --- |
| Máquinas do cluster | Geridas pelo modo automático do EKS | Grupo de máquinas com escala automática |
| Certificado de entrada | Criado no ACM; valide pelos registros DNS da saída `validacao_do_certificado` | Importado no Key Vault com o nome `certificado-de-entrada`, em PEM |
| Chave trazida pelo fundo | Disponível | Ainda não |
| Cópia em outra região | Opcional | Ainda não |
| Secrets do cluster | Cifrados com a chave do fundo | Cifrados com chave da Microsoft |
