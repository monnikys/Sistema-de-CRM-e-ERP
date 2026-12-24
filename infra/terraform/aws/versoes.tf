terraform {
  required_version = ">= 1.15"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.9"
    }
  }

  # Balde, chave e região vêm de um arquivo por ambiente (veja ../LEIAME.md).
  backend "s3" {
    use_lockfile = true
    encrypt      = true
  }
}

provider "aws" {
  region = var.regiao

  # Impede aplicar as variáveis de um fundo na conta de outro.
  allowed_account_ids = [var.conta]

  dynamic "assume_role" {
    for_each = var.papel_de_implantacao == null ? [] : [var.papel_de_implantacao]
    content {
      role_arn     = assume_role.value.arn
      external_id  = assume_role.value.identificador_externo
      session_name = "implantacao-${module.nomes.prefixo}"
    }
  }

  default_tags {
    tags = module.nomes.etiquetas
  }
}

module "nomes" {
  source = "../comum/nomes"

  fundo     = var.fundo
  ambiente  = var.ambiente
  etiquetas = var.etiquetas
}

data "aws_caller_identity" "atual" {}
data "aws_partition" "atual" {}

locals {
  prefixo = module.nomes.prefixo
  # Namespace da plataforma no Kubernetes, usado nas permissões das contas de serviço.
  namespace = "plataforma"
}
