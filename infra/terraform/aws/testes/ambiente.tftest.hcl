# Testes sem conta na AWS: o provedor é simulado e nada é criado.
# Execução: terraform init -backend=false && terraform test -test-directory=testes

mock_provider "aws" {
  mock_data "aws_iam_policy_document" {
    defaults = { json = "{\"Version\":\"2012-10-17\",\"Statement\":[]}" }
  }
  mock_data "aws_partition" {
    defaults = { partition = "aws" }
  }
  mock_resource "aws_kms_key" {
    defaults = { arn = "arn:aws:kms:sa-east-1:111122223333:key/00000000-0000-0000-0000-000000000000" }
  }
  mock_resource "aws_iam_role" {
    defaults = { arn = "arn:aws:iam::111122223333:role/teste" }
  }
  mock_resource "aws_cloudwatch_log_group" {
    defaults = { arn = "arn:aws:logs:sa-east-1:111122223333:log-group:teste" }
  }
  mock_resource "aws_wafv2_web_acl" {
    defaults = { arn = "arn:aws:wafv2:sa-east-1:111122223333:regional/webacl/teste/1" }
  }
  mock_resource "aws_acm_certificate" {
    defaults = { arn = "arn:aws:acm:sa-east-1:111122223333:certificate/teste" }
  }
  mock_resource "aws_iam_openid_connect_provider" {
    defaults = { arn = "arn:aws:iam::111122223333:oidc-provider/teste" }
  }
  mock_resource "aws_db_instance" {
    defaults = {
      arn                = "arn:aws:rds:sa-east-1:111122223333:db:teste"
      address            = "teste.sa-east-1.rds.amazonaws.com"
      master_user_secret = [{ secret_arn = "arn:aws:secretsmanager:sa-east-1:111122223333:secret:rds" }]
    }
  }
  mock_resource "aws_eks_cluster" {
    defaults = {
      identity = [{ oidc = [{ issuer = "https://oidc.eks.sa-east-1.amazonaws.com/id/TESTE" }] }]
    }
  }
}

variables {
  fundo                      = "exemplo"
  nome_do_fundo              = "Fundo de Pensão Exemplo"
  ambiente                   = "producao"
  conta                      = "111122223333"
  enderecos                  = { plataforma = "plataforma.exemplo", identidade = "identidade.exemplo" }
  administradores_do_cluster = ["arn:aws:iam::111122223333:role/operacao"]
  chave_publica_das_copias   = "age1ql3z7hjy54pw3hyww5ayyfg7zqgvc7w3j2elw8zmrj2kg5sfn9aqmcac8p"
}

run "producao_com_valores_padrao" {
  command = apply

  assert {
    condition     = aws_db_instance.banco.multi_az && aws_db_instance.banco.storage_encrypted && !aws_db_instance.banco.publicly_accessible
    error_message = "O banco de produção deve ter réplica em outra zona, criptografia e nenhum acesso público."
  }
  assert {
    condition     = aws_db_instance.banco.backup_retention_period == 35 && aws_db_instance.banco.deletion_protection
    error_message = "O banco deve guardar 35 dias de cópias e ter proteção contra exclusão."
  }
  assert {
    condition     = !aws_eks_cluster.principal.vpc_config[0].endpoint_public_access
    error_message = "Sem redes de administração, a API do cluster deve ser privada."
  }
  assert {
    condition     = length(aws_nat_gateway.saida) == 3
    error_message = "A produção deve ter saída própria em cada zona."
  }
  assert {
    condition     = alltrue([for balde in aws_s3_bucket.arquivos : balde.object_lock_enabled])
    error_message = "Os baldes devem ter bloqueio de objetos."
  }
  assert {
    condition     = length(aws_db_instance_automated_backups_replication.banco) == 0
    error_message = "Nenhum dado pode sair do Brasil sem configuração expressa."
  }
  assert {
    condition     = yamldecode(output.valores_helm).rede.dns == ["172.20.0.10/32"]
    error_message = "O pacote precisa do endereço do DNS do cluster."
  }
}

run "chave_trazida_pelo_fundo" {
  command = apply

  variables {
    chave_do_fundo = "arn:aws:kms:sa-east-1:444455556666:key/11111111-1111-1111-1111-111111111111"
  }
  assert {
    condition     = length(aws_kms_key.fundo) == 0 && aws_db_instance.banco.kms_key_id == var.chave_do_fundo
    error_message = "Com a chave do fundo, o banco deve usá-la e nenhuma outra deve ser criada."
  }
}

run "recusa_api_aberta" {
  command = plan

  variables {
    redes_de_administracao = ["0.0.0.0/0"]
  }
  expect_failures = [var.redes_de_administracao]
}
