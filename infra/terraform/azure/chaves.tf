# Cofre exclusivo do ambiente: chave do fundo (em módulo de segurança de hardware), senhas,
# chaves de criptografia da aplicação e certificado de entrada.

resource "azurerm_key_vault" "principal" {
  name                       = "${local.prefixo}-${random_string.sufixo.result}"
  resource_group_name        = local.grupo
  location                   = local.regiao
  tenant_id                  = var.diretorio
  sku_name                   = "premium"
  rbac_authorization_enabled = true
  purge_protection_enabled   = true
  soft_delete_retention_days = 90
  tags                       = local.etiquetas

  # Quem aplica o Terraform precisa estar em uma das redes de administração ou na rede privada.
  public_network_access_enabled = length(var.redes_de_administracao) > 0
  network_acls {
    bypass         = "AzureServices"
    default_action = "Deny"
    ip_rules       = var.redes_de_administracao
  }
}

resource "azurerm_role_assignment" "administracao_do_cofre" {
  scope                = azurerm_key_vault.principal.id
  role_definition_name = "Key Vault Administrator"
  principal_id         = data.azurerm_client_config.atual.object_id
}

resource "azurerm_key_vault_key" "fundo" {
  name         = "dados"
  key_vault_id = azurerm_key_vault.principal.id
  key_type     = "RSA-HSM"
  key_size     = 3072
  key_opts     = ["wrapKey", "unwrapKey"]
  tags         = local.etiquetas

  rotation_policy {
    automatic {
      time_after_creation = "P1Y"
    }
  }

  lifecycle {
    prevent_destroy = true
  }

  depends_on = [azurerm_role_assignment.administracao_do_cofre]
}

# Identidade com que o banco e o armazenamento usam a chave do fundo.
resource "azurerm_user_assigned_identity" "criptografia" {
  name                = "${local.prefixo}-criptografia"
  resource_group_name = local.grupo
  location            = local.regiao
  tags                = local.etiquetas
}

resource "azurerm_role_assignment" "criptografia" {
  scope                = azurerm_key_vault.principal.id
  role_definition_name = "Key Vault Crypto Service Encryption User"
  principal_id         = azurerm_user_assigned_identity.criptografia.principal_id
}
