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

variable "conta" {
  description = "Número da conta AWS que recebe o ambiente."
  type        = string

  validation {
    condition     = can(regex("^[0-9]{12}$", var.conta))
    error_message = "O número da conta tem 12 dígitos."
  }
}

variable "regiao" {
  description = "Região da AWS. Os dados ficam no Brasil por padrão."
  type        = string
  default     = "sa-east-1"
}

variable "papel_de_implantacao" {
  description = "Papel temporário liberado pelo fundo, quando a conta é dele (veja acesso-fornecedor/)."
  type = object({
    arn                   = string
    identificador_externo = string
  })
  default = null
}

# Rede

variable "rede" {
  description = "Faixa de endereços da rede (/16), sem conflito com a rede interna do fundo."
  type        = string
  default     = "10.40.0.0/16"

  validation {
    condition     = can(cidrhost(var.rede, 0)) && endswith(var.rede, "/16")
    error_message = "Informe uma faixa /16."
  }
}

variable "zonas" {
  description = "Zonas de disponibilidade (três)."
  type        = list(string)
  default     = ["sa-east-1a", "sa-east-1b", "sa-east-1c"]

  validation {
    condition     = length(var.zonas) == 3
    error_message = "O ambiente usa três zonas."
  }
}

variable "saida_por_zona" {
  description = "Um NAT Gateway por zona. Com false, um só: mais barato, mas a queda de uma zona interrompe a saída."
  type        = bool
  default     = true
}

# Cluster

variable "versao_kubernetes" {
  description = "Versão do Kubernetes. Confira o fim do suporte padrão na documentação do EKS."
  type        = string
  default     = "1.36"
}

variable "redes_de_administracao" {
  description = "Endereços que acessam a API do Kubernetes pela internet. Vazio mantém a API só na rede privada."
  type        = list(string)
  default     = []

  validation {
    condition     = !contains(var.redes_de_administracao, "0.0.0.0/0")
    error_message = "A API do Kubernetes não pode ficar aberta a toda a internet."
  }
}

variable "administradores_do_cluster" {
  description = "ARNs dos papéis IAM com administração do cluster."
  type        = set(string)
}

# Banco de dados

variable "banco" {
  description = "Tamanho e continuidade do PostgreSQL."
  type = object({
    classe           = optional(string, "db.m7g.large")
    armazenamento_gb = optional(number, 100)
    limite_gb        = optional(number, 1000)
    alta_disponib    = optional(bool, true)
    retencao_dias    = optional(number, 35)
  })
  default = {}
}

# Chaves e cópias

variable "chave_do_fundo" {
  description = "ARN de uma chave KMS do próprio fundo. Vazio cria uma chave exclusiva neste ambiente."
  type        = string
  default     = null
}

variable "copias" {
  description = <<-TEXTO
    Retenção das cópias. No modo COMPLIANCE, ninguém apaga nem encurta a retenção de um arquivo já
    gravado, nem a conta raiz. Confirme os prazos com o fundo antes de usá-lo.
  TEXTO
  type = object({
    modo                  = optional(string, "GOVERNANCE")
    retencao_banco_dias   = optional(number, 35)
    descarte_banco_dias   = optional(number, 400)
    retencao_trilha_anos  = optional(number, 5)
    regiao_de_recuperacao = optional(string)
  })
  default = {}

  validation {
    condition     = contains(["GOVERNANCE", "COMPLIANCE"], var.copias.modo)
    error_message = "O modo deve ser GOVERNANCE ou COMPLIANCE."
  }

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

variable "redes_dos_usuarios" {
  description = "Endereços que podem abrir a plataforma. Vazio libera a internet, atrás do firewall de aplicação."
  type        = list(string)
  default     = []
}

variable "limite_de_requisicoes" {
  description = "Requisições por endereço de origem a cada 5 minutos. Considere quantos usuários saem pelo mesmo endereço."
  type        = number
  default     = 5000
}

variable "retencao_logs_dias" {
  description = "Retenção dos logs no CloudWatch."
  type        = number
  default     = 365
}

variable "versao_dos_segredos" {
  description = "Aumente para gerar novas senhas do banco. Não afeta as chaves de criptografia de dados."
  type        = number
  default     = 1
}
