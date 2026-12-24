resource "azurerm_virtual_network" "principal" {
  name                = local.prefixo
  resource_group_name = local.grupo
  location            = local.regiao
  address_space       = [var.rede]
  tags                = local.etiquetas
}

resource "azurerm_subnet" "cluster" {
  name                            = "cluster"
  resource_group_name             = local.grupo
  virtual_network_name            = azurerm_virtual_network.principal.name
  address_prefixes                = [cidrsubnet(var.rede, 4, 1)]
  default_outbound_access_enabled = false
}

resource "azurerm_subnet" "balanceador" {
  name                            = "balanceador"
  resource_group_name             = local.grupo
  virtual_network_name            = azurerm_virtual_network.principal.name
  address_prefixes                = [cidrsubnet(var.rede, 8, 0)]
  default_outbound_access_enabled = false

  delegation {
    name = "balanceador"
    service_delegation {
      name    = "Microsoft.ServiceNetworking/trafficControllers"
      actions = ["Microsoft.Network/virtualNetworks/subnets/join/action"]
    }
  }
}

resource "azurerm_subnet" "banco" {
  name                            = "banco"
  resource_group_name             = local.grupo
  virtual_network_name            = azurerm_virtual_network.principal.name
  address_prefixes                = [cidrsubnet(var.rede, 8, 10)]
  default_outbound_access_enabled = false

  delegation {
    name = "banco"
    service_delegation {
      name    = "Microsoft.DBforPostgreSQL/flexibleServers"
      actions = ["Microsoft.Network/virtualNetworks/subnets/join/action"]
    }
  }
}

resource "azurerm_subnet" "privada" {
  name                            = "pontos-privados"
  resource_group_name             = local.grupo
  virtual_network_name            = azurerm_virtual_network.principal.name
  address_prefixes                = [cidrsubnet(var.rede, 8, 11)]
  default_outbound_access_enabled = false
}

# Só o cluster chega ao banco.
resource "azurerm_network_security_group" "banco" {
  name                = "${local.prefixo}-banco"
  resource_group_name = local.grupo
  location            = local.regiao
  tags                = local.etiquetas

  security_rule {
    name                       = "cluster"
    priority                   = 100
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_address_prefix      = azurerm_subnet.cluster.address_prefixes[0]
    source_port_range          = "*"
    destination_address_prefix = "*"
    destination_port_range     = "5432"
  }

  # Réplica em outra zona.
  security_rule {
    name                       = "replica"
    priority                   = 110
    direction                  = "Inbound"
    access                     = "Allow"
    protocol                   = "Tcp"
    source_address_prefix      = azurerm_subnet.banco.address_prefixes[0]
    source_port_range          = "*"
    destination_address_prefix = "*"
    destination_port_range     = "5432"
  }

  security_rule {
    name                       = "bloqueio"
    priority                   = 4096
    direction                  = "Inbound"
    access                     = "Deny"
    protocol                   = "*"
    source_address_prefix      = "*"
    source_port_range          = "*"
    destination_address_prefix = "*"
    destination_port_range     = "*"
  }
}

resource "azurerm_subnet_network_security_group_association" "banco" {
  subnet_id                 = azurerm_subnet.banco.id
  network_security_group_id = azurerm_network_security_group.banco.id
}

# Saída do cluster por um endereço fixo, que o fundo pode liberar no próprio firewall.
resource "azurerm_public_ip" "saida" {
  name                = "${local.prefixo}-saida"
  resource_group_name = local.grupo
  location            = local.regiao
  allocation_method   = "Static"
  sku                 = "StandardV2"
  zones               = ["1", "2", "3"]
  tags                = local.etiquetas
}

resource "azurerm_nat_gateway" "saida" {
  name                = "${local.prefixo}-saida"
  resource_group_name = local.grupo
  location            = local.regiao
  # Esta versão atende às três zonas com um único recurso.
  sku_name = "StandardV2"
  zones    = ["1", "2", "3"]
  tags     = local.etiquetas
}

resource "azurerm_nat_gateway_public_ip_association" "saida" {
  nat_gateway_id       = azurerm_nat_gateway.saida.id
  public_ip_address_id = azurerm_public_ip.saida.id
}

resource "azurerm_subnet_nat_gateway_association" "cluster" {
  subnet_id      = azurerm_subnet.cluster.id
  nat_gateway_id = azurerm_nat_gateway.saida.id
}

# Endereços privados do cofre e do armazenamento.
locals {
  zonas_privadas = {
    cofre         = "privatelink.vaultcore.azure.net"
    armazenamento = "privatelink.blob.core.windows.net"
    banco         = "${local.prefixo}.private.postgres.database.azure.com"
  }
}

resource "azurerm_private_dns_zone" "privada" {
  for_each = local.zonas_privadas

  name                = each.value
  resource_group_name = local.grupo
  tags                = local.etiquetas
}

resource "azurerm_private_dns_zone_virtual_network_link" "privada" {
  for_each = local.zonas_privadas

  name                = each.key
  private_dns_zone_id = azurerm_private_dns_zone.privada[each.key].id
  virtual_network_id  = azurerm_virtual_network.principal.id
  tags                = local.etiquetas
}

resource "azurerm_private_endpoint" "privado" {
  for_each = {
    cofre         = { id = azurerm_key_vault.principal.id, tipo = "vault" }
    armazenamento = { id = azurerm_storage_account.arquivos.id, tipo = "blob" }
  }

  name                = "${local.prefixo}-${each.key}"
  resource_group_name = local.grupo
  location            = local.regiao
  subnet_id           = azurerm_subnet.privada.id
  tags                = local.etiquetas

  private_service_connection {
    name                           = each.key
    private_connection_resource_id = each.value.id
    subresource_names              = [each.value.tipo]
    is_manual_connection           = false
  }

  private_dns_zone_group {
    name                 = each.key
    private_dns_zone_ids = [azurerm_private_dns_zone.privada[each.key].id]
  }
}
