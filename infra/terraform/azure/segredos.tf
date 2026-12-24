# Senhas e chaves geradas uma única vez e gravadas direto no cofre. São recursos efêmeros: os
# valores não ficam no estado nem nos planos do Terraform.

ephemeral "random_password" "administrador_do_banco" {
  length  = 40
  special = false
  # O Azure exige letras maiúsculas, minúsculas e números.
  min_upper   = 1
  min_lower   = 1
  min_numeric = 1
}

ephemeral "random_password" "banco" {
  for_each = toset(["proprietario", "aplicacao", "keycloak", "copia"])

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

resource "azurerm_key_vault_secret" "administrador_do_banco" {
  name         = "administrador-banco"
  key_vault_id = azurerm_key_vault.principal.id
  content_type = "application/json"
  value_wo = jsonencode({
    username = "administrador"
    password = ephemeral.random_password.administrador_do_banco.result
  })
  value_wo_version = var.versao_dos_segredos

  depends_on = [azurerm_role_assignment.administracao_do_cofre]
}

resource "azurerm_key_vault_secret" "banco" {
  name             = "banco"
  key_vault_id     = azurerm_key_vault.principal.id
  content_type     = "application/json"
  value_wo         = jsonencode({ for usuario, senha in ephemeral.random_password.banco : usuario => senha.result })
  value_wo_version = var.versao_dos_segredos

  depends_on = [azurerm_role_assignment.administracao_do_cofre]
}

# ATENÇÃO: sem estas chaves, os CPFs e dados bancários gravados não podem ser lidos. A versão é fixa
# de propósito: a troca é manual, com a inclusão de uma chave nova (docs/auditoria-e-privacidade.md).
resource "azurerm_key_vault_secret" "criptografia" {
  name         = "criptografia"
  key_vault_id = azurerm_key_vault.principal.id
  content_type = "application/json"
  value_wo = jsonencode({
    APLICACAO_CRIPTOGRAFIA_CHAVEATUAL  = "c1"
    APLICACAO_CRIPTOGRAFIA_CHAVES_C1   = ephemeral.random_bytes.chave["dados"].base64
    APLICACAO_CRIPTOGRAFIA_CHAVEINDICE = ephemeral.random_bytes.chave["indice"].base64
  })
  value_wo_version = 1

  lifecycle {
    prevent_destroy = true
  }

  depends_on = [azurerm_role_assignment.administracao_do_cofre]
}

# O segredo do diretório do fundo é preenchido à mão, com o valor que o fundo entregar.
resource "azurerm_key_vault_secret" "identidade" {
  name         = "identidade"
  key_vault_id = azurerm_key_vault.principal.id
  content_type = "application/json"
  value_wo = jsonencode({
    administrador = ephemeral.random_password.administrador_da_identidade.result
    diretorio     = "preencher"
  })
  value_wo_version = 1

  depends_on = [azurerm_role_assignment.administracao_do_cofre]
}
