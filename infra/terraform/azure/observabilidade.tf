# Logs dos contêineres, do cluster, do banco, do cofre e do balanceador em um só lugar. De lá, uma
# regra de exportação pode levá-los ao SIEM do fundo.

resource "azurerm_log_analytics_workspace" "principal" {
  name                = local.prefixo
  resource_group_name = local.grupo
  location            = local.regiao
  sku                 = "PerGB2018"
  retention_in_days   = var.retencao_logs_dias
  tags                = local.etiquetas
}

resource "azurerm_monitor_diagnostic_setting" "logs" {
  for_each = {
    cluster     = { id = azurerm_kubernetes_cluster.principal.id, categorias = ["kube-audit-admin", "kube-apiserver", "guard"] }
    cofre       = { id = azurerm_key_vault.principal.id, categorias = ["AuditEvent"] }
    banco       = { id = azurerm_postgresql_flexible_server.banco.id, categorias = ["PostgreSQLLogs"] }
    balanceador = { id = azurerm_application_load_balancer.entrada.id, categorias = ["TrafficControllerAccessLog", "TrafficControllerFirewallLog"] }
    arquivos    = { id = "${azurerm_storage_account.arquivos.id}/blobServices/default", categorias = ["StorageRead", "StorageWrite", "StorageDelete"] }
  }

  name                       = "logs"
  target_resource_id         = each.value.id
  log_analytics_workspace_id = azurerm_log_analytics_workspace.principal.id

  dynamic "enabled_log" {
    for_each = each.value.categorias
    content {
      category = enabled_log.value
    }
  }
}
