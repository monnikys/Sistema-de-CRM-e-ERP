variable "fundo" {
  description = "Identificador curto do fundo."
  type        = string
}

variable "ambiente" {
  description = "homologacao ou producao."
  type        = string
}

variable "etiquetas" {
  description = "Etiquetas adicionais exigidas pelo fundo."
  type        = map(string)
  default     = {}
}

variable "assinatura" {
  description = "Identificador da assinatura do Azure que recebe o ambiente."
  type        = string
}

variable "diretorio" {
  description = "Identificador do diretório (tenant) do Microsoft Entra ID."
  type        = string
}

variable "regiao" {
  description = "Região do Azure. Os dados ficam no Brasil por padrão."
  type        = string
  default     = "brazilsouth"
}

# Rede

variable "rede" {
  description = "Faixa de endereços da rede (/16), sem conflito com a rede interna do fundo."
  type        = string
  default     = "10.50.0.0/16"

  validation {
    condition     = can(cidrhost(var.rede, 0)) && endswith(var.rede, "/16")
    error_message = "Informe uma faixa /16."
  }
}

# Cluster

variable "versao_kubernetes" {
  description = "Versão do Kubernetes. Confira o fim do suporte na documentação do AKS."
  type        = string
  default     = "1.36"
}

variable "maquinas" {
  description = "Tamanho e quantidade das máquinas do cluster."
  type = object({
    tamanho = optional(string, "Standard_D4ds_v5")
    minimo  = optional(number, 3)
    maximo  = optional(number, 6)
  })
  default = {}
}

variable "redes_de_administracao" {
  description = "Endereços que acessam a API do Kubernetes e o cofre de chaves pela internet. Vazio mantém a API só na rede privada."
  type        = list(string)
  default     = []

  validation {
    condition     = !contains(var.redes_de_administracao, "0.0.0.0/0")
    error_message = "A administração não pode ficar aberta a toda a internet."
  }
}

variable "administradores_do_cluster" {
  description = "Identificadores dos grupos do Entra ID com administração do cluster."
  type        = set(string)
}

# Banco de dados

variable "banco" {
  description = "Tamanho e continuidade do PostgreSQL."
  type = object({
    classe           = optional(string, "GP_Standard_D2ds_v5")
    armazenamento_mb = optional(number, 131072)
    alta_disponib    = optional(bool, true)
    retencao_dias    = optional(number, 35)
    # Copia também para a região pareada, fora do Brasil no caso de Brazil South: é transferência
    # internacional de dados (LGPD, art. 33) e precisa da concordância do fundo.
    copia_em_outra_regiao = optional(bool, false)
  })
  default = {}

  validation {
    condition     = !var.banco.copia_em_outra_regiao
    error_message = "A cópia em outra região exige uma segunda chave de criptografia, ainda não configurada neste módulo."
  }
}

# Cópias

variable "copias" {
  description = <<-TEXTO
    Retenção das cópias. Com "travada", ninguém apaga nem encurta a retenção, nem a Microsoft.
    Confirme os prazos com o fundo antes de travar.
  TEXTO
  type = object({
    travada              = optional(bool, false)
    retencao_banco_dias  = optional(number, 35)
    descarte_banco_dias  = optional(number, 400)
    retencao_trilha_dias = optional(number, 1827)
  })
  default = {}

  validation {
    condition     = var.copias.descarte_banco_dias > var.copias.retencao_banco_dias
    error_message = "O descarte precisa ocorrer depois da retenção."
  }
}

variable "chave_publica_das_copias" {
  description = "Chave pública age do fundo, usada para cifrar as cópias. A privada fica só com o fundo."
  type        = string

  validation {
    condition     = can(regex("^age1[a-z0-9]{50,}$", var.chave_publica_das_copias))
    error_message = "Informe uma chave pública age (começa com \"age1\")."
  }
}

# Entrada

variable "enderecos" {
  description = "Nomes DNS da plataforma e do Keycloak."
  type = object({
    plataforma = string
    identidade = string
  })
}

variable "nome_do_fundo" {
  description = "Nome mostrado na tela de login."
  type        = string
}

variable "limite_de_requisicoes" {
  description = "Requisições por endereço de origem a cada minuto. Considere quantos usuários saem pelo mesmo endereço."
  type        = number
  default     = 1000
}

variable "retencao_logs_dias" {
  description = "Retenção dos logs no Azure Monitor."
  type        = number
  default     = 365
}

variable "versao_dos_segredos" {
  description = "Aumente para gerar novas senhas do banco. Não afeta as chaves de criptografia de dados."
  type        = number
  default     = 1
}
