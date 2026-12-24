# Permissões das contas de serviço do Kubernetes, por identidade federada. Sem chaves fixas.

locals {
  contas_de_servico = {
    segredos    = "system:serviceaccount:${local.namespace}:segredos"
    copias      = "system:serviceaccount:${local.namespace}:copias"
    balanceador = "system:serviceaccount:azure-alb-system:alb-controller-sa"
  }
}

resource "azurerm_user_assigned_identity" "conta" {
  for_each = local.contas_de_servico

  name                = "${local.prefixo}-${each.key}"
  resource_group_name = local.grupo
  location            = local.regiao
  tags                = local.etiquetas
}

resource "azurerm_federated_identity_credential" "conta" {
  for_each = local.contas_de_servico

  name                      = each.key
  user_assigned_identity_id = azurerm_user_assigned_identity.conta[each.key].id
  issuer                    = azurerm_kubernetes_cluster.principal.oidc_issuer_url
  subject                   = each.value
  audience                  = ["api://AzureADTokenExchange"]
}

# Leitura do cofre, pelo External Secrets Operator.
resource "azurerm_role_assignment" "segredos" {
  scope                = azurerm_key_vault.principal.id
  role_definition_name = "Key Vault Secrets User"
  principal_id         = azurerm_user_assigned_identity.conta["segredos"].principal_id
}

# Gravação das cópias. Apagar continua impedido pela imutabilidade dos contêineres.
resource "azurerm_role_assignment" "copias" {
  for_each = azurerm_storage_container.arquivos

  scope                = each.value.id
  role_definition_name = "Storage Blob Data Contributor"
  principal_id         = azurerm_user_assigned_identity.conta["copias"].principal_id
}

# Configuração do balanceador, pelo controlador instalado no cluster.
resource "azurerm_role_assignment" "balanceador" {
  scope                = azurerm_resource_group.principal.id
  role_definition_name = "AppGw for Containers Configuration Manager"
  principal_id         = azurerm_user_assigned_identity.conta["balanceador"].principal_id
}

resource "azurerm_role_assignment" "rede_do_balanceador" {
  scope                = azurerm_subnet.balanceador.id
  role_definition_name = "Network Contributor"
  principal_id         = azurerm_user_assigned_identity.conta["balanceador"].principal_id
}

resource "azurerm_role_assignment" "leitura_do_balanceador" {
  scope                = azurerm_kubernetes_cluster.principal.node_resource_group_id
  role_definition_name = "Reader"
  principal_id         = azurerm_user_assigned_identity.conta["balanceador"].principal_id
}
