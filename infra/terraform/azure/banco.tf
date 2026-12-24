resource "azurerm_postgresql_flexible_server" "banco" {
  name                = "${local.prefixo}-${random_string.sufixo.result}"
  resource_group_name = local.grupo
  location            = local.regiao
  version             = "18"
  sku_name            = var.banco.classe
  zone                = "1"
  tags                = local.etiquetas

  storage_mb        = var.banco.armazenamento_mb
  auto_grow_enabled = true

  # Só acessível pela rede privada.
  delegated_subnet_id           = azurerm_subnet.banco.id
  private_dns_zone_id           = azurerm_private_dns_zone.privada["banco"].id
  public_network_access_enabled = false

  administrator_login               = "administrador"
  administrator_password_wo         = ephemeral.random_password.administrador_do_banco.result
  administrator_password_wo_version = var.versao_dos_segredos

  authentication {
    password_auth_enabled = true
  }

  dynamic "high_availability" {
    for_each = var.banco.alta_disponib ? [1] : []
    content {
      mode                      = "ZoneRedundant"
      standby_availability_zone = "2"
    }
  }

  # Restauração para qualquer instante dentro da retenção.
  backup_retention_days        = var.banco.retencao_dias
  geo_redundant_backup_enabled = var.banco.copia_em_outra_regiao

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.criptografia.id]
  }

  customer_managed_key {
    key_vault_key_id                  = azurerm_key_vault_key.fundo.id
    primary_user_assigned_identity_id = azurerm_user_assigned_identity.criptografia.id
  }

  maintenance_window {
    day_of_week  = 0
    start_hour   = 7
    start_minute = 30
  }

  lifecycle {
    prevent_destroy = true
    # Depois de uma troca automática, a zona principal pode ser a outra.
    ignore_changes = [zone, high_availability[0].standby_availability_zone]
  }

  depends_on = [
    azurerm_role_assignment.criptografia,
    azurerm_private_dns_zone_virtual_network_link.privada,
    azurerm_subnet_network_security_group_association.banco,
  ]
}

# Os comandos podem conter dados pessoais; a trilha da aplicação registra os acessos.
resource "azurerm_postgresql_flexible_server_configuration" "banco" {
  for_each = {
    require_secure_transport          = "on"
    log_statement                     = "none"
    log_parameter_max_length          = "0"
    log_parameter_max_length_on_error = "0"
  }

  name      = each.key
  server_id = azurerm_postgresql_flexible_server.banco.id
  value     = each.value
}
