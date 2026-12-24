# Senhas e chaves geradas uma única vez e gravadas direto no Secrets Manager. São recursos efêmeros:
# os valores não ficam no estado nem nos planos do Terraform.

locals {
  usuarios_do_banco = toset(["proprietario", "aplicacao", "keycloak", "copia"])
  segredos          = toset(["banco", "criptografia", "identidade"])
}

ephemeral "random_password" "banco" {
  for_each = local.usuarios_do_banco

  length  = 40
  special = false
}

ephemeral "random_password" "administrador_da_identidade" {
  length  = 40
  special = false
}

ephemeral "random_bytes" "chave" {
  for_each = toset(["dados", "indice"])

  length = 32
}

resource "aws_secretsmanager_secret" "ambiente" {
  for_each = local.segredos

  name                    = "${local.prefixo}/${each.key}"
  kms_key_id              = local.chave
  recovery_window_in_days = 30
}

resource "aws_secretsmanager_secret_version" "banco" {
  secret_id                = aws_secretsmanager_secret.ambiente["banco"].id
  secret_string_wo         = jsonencode({ for usuario, senha in ephemeral.random_password.banco : usuario => senha.result })
  secret_string_wo_version = var.versao_dos_segredos
}

# ATENÇÃO: sem estas chaves, os CPFs e dados bancários gravados não podem ser lidos. A versão é fixa
# de propósito: a troca é manual, com a inclusão de uma chave nova (docs/auditoria-e-privacidade.md).
resource "aws_secretsmanager_secret_version" "criptografia" {
  secret_id = aws_secretsmanager_secret.ambiente["criptografia"].id
  secret_string_wo = jsonencode({
    APLICACAO_CRIPTOGRAFIA_CHAVEATUAL  = "c1"
    APLICACAO_CRIPTOGRAFIA_CHAVES_C1   = ephemeral.random_bytes.chave["dados"].base64
    APLICACAO_CRIPTOGRAFIA_CHAVEINDICE = ephemeral.random_bytes.chave["indice"].base64
  })
  secret_string_wo_version = 1

  lifecycle {
    prevent_destroy = true
  }
}

# O segredo do diretório do fundo é preenchido à mão, com o valor que o fundo entregar.
resource "aws_secretsmanager_secret_version" "identidade" {
  secret_id = aws_secretsmanager_secret.ambiente["identidade"].id
  secret_string_wo = jsonencode({
    administrador = ephemeral.random_password.administrador_da_identidade.result
    diretorio     = "preencher"
  })
  secret_string_wo_version = 1
}
