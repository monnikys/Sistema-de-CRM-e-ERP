resource "azurerm_user_assigned_identity" "cluster" {
  name                = "${local.prefixo}-cluster"
  resource_group_name = local.grupo
  location            = local.regiao
  tags                = local.etiquetas
}

resource "azurerm_role_assignment" "rede_do_cluster" {
  scope                = azurerm_subnet.cluster.id
  role_definition_name = "Network Contributor"
  principal_id         = azurerm_user_assigned_identity.cluster.principal_id
}

locals {
  administracao_publica = length(var.redes_de_administracao) > 0
}

resource "azurerm_kubernetes_cluster" "principal" {
  name                = local.prefixo
  resource_group_name = local.grupo
  location            = local.regiao
  dns_prefix          = local.prefixo
  kubernetes_version  = var.versao_kubernetes
  sku_tier            = var.ambiente == "producao" ? "Standard" : "Free"
  tags                = local.etiquetas

  # Correções aplicadas sozinhas, na janela de manutenção; versões menores são decisão do operador.
  automatic_upgrade_channel = "patch"
  node_os_upgrade_channel   = "NodeImage"

  private_cluster_enabled = !local.administracao_publica
  # Acesso só com contas do Entra ID; não há credencial local de administrador.
  local_account_disabled    = true
  oidc_issuer_enabled       = true
  workload_identity_enabled = true
  azure_policy_enabled      = true
  image_cleaner_enabled     = true
  # Impede comandos no cluster pelo portal, que contornariam a restrição de rede.
  run_command_enabled = false

  dynamic "api_server_access_profile" {
    for_each = local.administracao_publica ? [1] : []
    content {
      authorized_ip_ranges = var.redes_de_administracao
    }
  }

  azure_active_directory_role_based_access_control {
    azure_rbac_enabled     = true
    tenant_id              = var.diretorio
    admin_group_object_ids = var.administradores_do_cluster
  }

  default_node_pool {
    name                        = "geral"
    vm_size                     = var.maquinas.tamanho
    vnet_subnet_id              = azurerm_subnet.cluster.id
    auto_scaling_enabled        = true
    min_count                   = var.maquinas.minimo
    max_count                   = var.maquinas.maximo
    zones                       = ["1", "2", "3"]
    os_sku                      = "AzureLinux"
    os_disk_type                = "Ephemeral"
    temporary_name_for_rotation = "troca"
    tags                        = local.etiquetas

    upgrade_settings {
      max_surge = "33%"
    }
  }

  node_provisioning_profile {
    mode = "Manual"
  }

  identity {
    type         = "UserAssigned"
    identity_ids = [azurerm_user_assigned_identity.cluster.id]
  }

  network_profile {
    network_plugin      = "azure"
    network_plugin_mode = "overlay"
    network_data_plane  = "cilium"
    network_policy      = "cilium"
    outbound_type       = "userAssignedNATGateway"
    pod_cidr            = "10.244.0.0/16"
    service_cidr        = "172.20.0.0/16"
    dns_service_ip      = "172.20.0.10"
  }

  # Horário de Brasília: madrugada de domingo.
  maintenance_window_auto_upgrade {
    frequency   = "Weekly"
    interval    = 1
    duration    = 4
    day_of_week = "Sunday"
    start_time  = "02:00"
    utc_offset  = "-03:00"
  }

  maintenance_window_node_os {
    frequency   = "Weekly"
    interval    = 1
    duration    = 4
    day_of_week = "Sunday"
    start_time  = "02:00"
    utc_offset  = "-03:00"
  }

  oms_agent {
    log_analytics_workspace_id      = azurerm_log_analytics_workspace.principal.id
    msi_auth_for_monitoring_enabled = true
  }

  lifecycle {
    # A quantidade de máquinas é ajustada pelo próprio cluster.
    ignore_changes = [default_node_pool[0].node_count]
  }

  depends_on = [
    azurerm_role_assignment.rede_do_cluster,
    azurerm_subnet_nat_gateway_association.cluster,
    azurerm_nat_gateway_public_ip_association.saida,
  ]
}
