# Convenção de nomes e etiquetas de todos os recursos de um ambiente, nas duas nuvens.

variable "fundo" {
  description = "Identificador curto do fundo, por exemplo \"exemplo\"."
  type        = string

  validation {
    condition     = can(regex("^[a-z][a-z0-9]{2,11}$", var.fundo))
    error_message = "Use de 3 a 12 letras minúsculas ou números, começando por letra."
  }
}

variable "ambiente" {
  description = "Tipo do ambiente: homologacao ou producao."
  type        = string

  validation {
    condition     = contains(["homologacao", "producao"], var.ambiente)
    error_message = "O ambiente deve ser homologacao ou producao."
  }
}

variable "etiquetas" {
  description = "Etiquetas adicionais exigidas pelo fundo, como o centro de custo."
  type        = map(string)
  default     = {}
}

locals {
  abreviacao = { homologacao = "hml", producao = "prd" }[var.ambiente]
}

output "prefixo" {
  description = "Prefixo dos nomes, por exemplo \"exemplo-prd\"."
  value       = "${var.fundo}-${local.abreviacao}"
}

output "etiquetas" {
  description = "Etiquetas aplicadas a todos os recursos."
  value = merge(var.etiquetas, {
    plataforma = "crm-erp"
    fundo      = var.fundo
    ambiente   = var.ambiente
    gerenciado = "terraform"
  })
}
