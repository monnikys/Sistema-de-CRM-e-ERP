terraform {
  required_version = ">= 1.15"

  required_providers {
    azurerm = {
      source  = "hashicorp/azurerm"
      version = "~> 5.16"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.9"
    }
  }

  # Conta de armazenamento, contêiner e chave vêm de um arquivo por ambiente (veja ../LEIAME.md).
  backend "azurerm" {
    use_azuread_auth = true
  }
}

provider "azurerm" {
  subscription_id     = var.assinatura
  tenant_id           = var.diretorio
  storage_use_azuread = true

  features {
    key_vault {
      # Um cofre apagado fica recuperável até o fim do prazo.
      purge_soft_delete_on_destroy = false
    }
    resource_group {
      prevent_deletion_if_contains_resources = true
    }
  }
}

module "nomes" {
  source = "../comum/nomes"

  fundo     = var.fundo
  ambiente  = var.ambiente
  etiquetas = var.etiquetas
}

data "azurerm_client_config" "atual" {}

# Cofres e contas de armazenamento têm nomes únicos em todo o Azure.
resource "random_string" "sufixo" {
  length  = 5
  upper   = false
  special = false
}

resource "azurerm_resource_group" "principal" {
  name     = local.prefixo
  location = var.regiao
  tags     = module.nomes.etiquetas
}

locals {
  prefixo   = module.nomes.prefixo
  etiquetas = module.nomes.etiquetas
  regiao    = azurerm_resource_group.principal.location
  grupo     = azurerm_resource_group.principal.name
  # Namespace da plataforma no Kubernetes, usado nas permissões das contas de serviço.
  namespace = "plataforma"
}
