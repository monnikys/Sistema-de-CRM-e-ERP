# Cópias do banco e da trilha em contêineres imutáveis: durante a retenção, os arquivos não podem ser
# alterados nem apagados.

resource "azurerm_storage_account" "arquivos" {
  name                = "${replace(local.prefixo, "-", "")}${random_string.sufixo.result}"
  resource_group_name = local.grupo
  location            = local.regiao
  account_tier        = "Standard"
  # Três zonas da mesma região: os dados não saem do Brasil.
  account_replication_type = "ZRS"
  tags                     = local.etiquetas

  min_tls_version                 = "TLS1_2"
  https_traffic_only_enabled      = true
  allow_nested_items_to_be_public = false
  # Acesso só por identidades do Entra ID, sem chaves compartilhadas.
  shared_access_key_enabled         = false
  default_to_oauth_authentication   = true
  infrastructure_encryption_enabled = true
  public_network_access             = "Disabled"
  cross_tenant_replication_enabled  = false

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.criptografia.id]
  }

  customer_managed_key {
    key_vault_key_id          = azurerm_key_vault_key.fundo.versionless_id
    user_assigned_identity_id = azurerm_user_assigned_identity.criptografia.id
  }

  blob_properties {
    versioning_enabled = true
    delete_retention_policy {
      days = 30
    }
    container_delete_retention_policy {
      days = 30
    }
  }

  lifecycle {
    prevent_destroy = true
  }

  depends_on = [azurerm_role_assignment.criptografia]
}

resource "azurerm_storage_container" "arquivos" {
  for_each = {
    copias = var.copias.retencao_banco_dias
    trilha = var.copias.retencao_trilha_dias
  }

  name                  = each.key
  storage_account_id    = azurerm_storage_account.arquivos.id
  container_access_type = "private"
}

resource "azurerm_storage_container_immutability_policy" "arquivos" {
  for_each = {
    copias = var.copias.retencao_banco_dias
    trilha = var.copias.retencao_trilha_dias
  }

  storage_container_resource_manager_id = azurerm_storage_container.arquivos[each.key].id
  immutability_period_in_days           = each.value
  locked                                = var.copias.travada
}

resource "azurerm_storage_management_policy" "arquivos" {
  storage_account_id = azurerm_storage_account.arquivos.id

  # A trilha não é apagada automaticamente: o descarte depende do prazo definido pelo fundo.
  rule {
    name    = "copias-do-banco"
    enabled = true
    filters {
      blob_types   = ["blockBlob"]
      prefix_match = ["copias/"]
    }
    actions {
      base_blob {
        tier_to_cold_after_days_since_modification_greater_than = 90
        delete_after_days_since_modification_greater_than       = var.copias.descarte_banco_dias
      }
      version {
        delete_after_days_since_creation = var.copias.descarte_banco_dias
      }
    }
  }
}
