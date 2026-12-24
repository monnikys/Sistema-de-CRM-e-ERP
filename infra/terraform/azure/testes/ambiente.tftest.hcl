# Testes sem conta no Azure: o provedor é simulado e nada é criado.
# Execução: terraform init -backend=false && terraform test -test-directory=testes

mock_provider "azurerm" {
  mock_data "azurerm_client_config" {
    defaults = { object_id = "00000000-0000-0000-0000-000000000001" }
  }
  mock_resource "azurerm_resource_group" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste" }
  }
  mock_resource "azurerm_subnet" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Network/virtualNetworks/teste/subnets/teste" }
  }
  mock_resource "azurerm_virtual_network" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Network/virtualNetworks/teste" }
  }
  mock_resource "azurerm_network_security_group" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Network/networkSecurityGroups/teste" }
  }
  mock_resource "azurerm_nat_gateway" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Network/natGateways/teste" }
  }
  mock_resource "azurerm_public_ip" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Network/publicIPAddresses/teste" }
  }
  mock_resource "azurerm_private_dns_zone" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Network/privateDnsZones/teste" }
  }
  mock_resource "azurerm_key_vault" {
    defaults = {
      id        = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.KeyVault/vaults/teste"
      vault_uri = "https://teste.vault.azure.net/"
    }
  }
  mock_resource "azurerm_key_vault_key" {
    defaults = {
      id             = "https://teste.vault.azure.net/keys/dados/00000000000000000000000000000000"
      versionless_id = "https://teste.vault.azure.net/keys/dados"
    }
  }
  mock_resource "azurerm_user_assigned_identity" {
    defaults = {
      id           = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.ManagedIdentity/userAssignedIdentities/teste"
      principal_id = "00000000-0000-0000-0000-000000000002"
      client_id    = "00000000-0000-0000-0000-000000000003"
    }
  }
  mock_resource "azurerm_storage_account" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Storage/storageAccounts/teste" }
  }
  mock_resource "azurerm_storage_container" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.Storage/storageAccounts/teste/blobServices/default/containers/teste" }
  }
  mock_resource "azurerm_log_analytics_workspace" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.OperationalInsights/workspaces/teste" }
  }
  mock_resource "azurerm_postgresql_flexible_server" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.DBforPostgreSQL/flexibleServers/teste" }
  }
  mock_resource "azurerm_kubernetes_cluster" {
    defaults = {
      id                     = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.ContainerService/managedClusters/teste"
      node_resource_group_id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/maquinas"
      oidc_issuer_url        = "https://brazilsouth.oic.prod-aks.azure.com/teste/"
    }
  }
  mock_resource "azurerm_application_load_balancer" {
    defaults = { id = "/subscriptions/00000000-0000-0000-0000-000000000000/resourceGroups/teste/providers/Microsoft.ServiceNetworking/trafficControllers/teste" }
  }
}

variables {
  fundo                      = "exemplo"
  nome_do_fundo              = "Fundo de Pensão Exemplo"
  ambiente                   = "producao"
  assinatura                 = "00000000-0000-0000-0000-000000000000"
  diretorio                  = "00000000-0000-0000-0000-000000000009"
  enderecos                  = { plataforma = "plataforma.exemplo", identidade = "identidade.exemplo" }
  administradores_do_cluster = ["00000000-0000-0000-0000-000000000004"]
  chave_publica_das_copias   = "age1ql3z7hjy54pw3hyww5ayyfg7zqgvc7w3j2elw8zmrj2kg5sfn9aqmcac8p"
}

run "producao_com_valores_padrao" {
  command = apply

  assert {
    condition     = azurerm_postgresql_flexible_server.banco.high_availability[0].mode == "ZoneRedundant" && !azurerm_postgresql_flexible_server.banco.public_network_access_enabled
    error_message = "O banco de produção deve ter réplica em outra zona e nenhum acesso público."
  }
  assert {
    condition     = azurerm_postgresql_flexible_server.banco.backup_retention_days == 35 && !azurerm_postgresql_flexible_server.banco.geo_redundant_backup_enabled
    error_message = "O banco deve guardar 35 dias de cópias, sem enviá-las para fora do Brasil."
  }
  assert {
    condition     = length(azurerm_postgresql_flexible_server.banco.customer_managed_key) == 1 && length(azurerm_storage_account.arquivos.customer_managed_key) == 1
    error_message = "O banco e o armazenamento devem usar a chave do fundo."
  }
  assert {
    condition     = azurerm_kubernetes_cluster.principal.private_cluster_enabled && azurerm_kubernetes_cluster.principal.local_account_disabled
    error_message = "Sem redes de administração, a API do cluster deve ser privada e sem contas locais."
  }
  assert {
    condition     = !azurerm_storage_account.arquivos.shared_access_key_enabled && azurerm_storage_account.arquivos.account_replication_type == "ZRS"
    error_message = "O armazenamento deve recusar chaves compartilhadas e ficar na mesma região."
  }
  assert {
    condition     = azurerm_web_application_firewall_policy.entrada.policy_settings[0].mode == "Prevention"
    error_message = "O firewall de aplicação deve bloquear, e não só registrar."
  }
}

run "recusa_administracao_aberta" {
  command = plan

  variables {
    redes_de_administracao = ["0.0.0.0/0"]
  }
  expect_failures = [var.redes_de_administracao]
}
