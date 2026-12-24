# Aplicado PELO FUNDO, na conta dele, para liberar a implantação ao fornecedor.
#
# O papel só pode ser assumido até a data informada e pelo papel indicado do
# fornecedor. Cada uso fica no CloudTrail do fundo, com o nome da sessão. Para encerrar antes, o fundo apaga este recurso.

terraform {
  required_version = ">= 1.15"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

variable "papel_do_fornecedor" {
  description = "ARN do papel da equipe de operação do fornecedor."
  type        = string
}

variable "identificador_externo" {
  description = "Valor combinado entre o fundo e o fornecedor, exigido a cada uso."
  type        = string
  sensitive   = true

  validation {
    condition     = length(var.identificador_externo) >= 16
    error_message = "Use ao menos 16 caracteres."
  }
}

variable "valido_ate" {
  description = "Fim da autorização, em UTC, por exemplo 2027-03-31T23:59:59Z."
  type        = string

  validation {
    condition     = can(formatdate("YYYY", var.valido_ate))
    error_message = "Use o formato 2027-03-31T23:59:59Z."
  }
}

variable "politicas" {
  description = <<-TEXTO
    Políticas concedidas. O padrão permite criar o ambiente, inclusive os papéis dele, e equivale na
    prática à administração da conta: use uma conta exclusiva da plataforma. Depois da implantação,
    troque por ReadOnlyAccess.
  TEXTO
  type        = set(string)
  default     = ["arn:aws:iam::aws:policy/AdministratorAccess"]
}

data "aws_iam_policy_document" "confianca" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "AWS"
      identifiers = [var.papel_do_fornecedor]
    }
    condition {
      test     = "StringEquals"
      variable = "sts:ExternalId"
      values   = [var.identificador_externo]
    }
    condition {
      test     = "DateLessThan"
      variable = "aws:CurrentTime"
      values   = [var.valido_ate]
    }
  }
}

resource "aws_iam_role" "fornecedor" {
  name                 = "implantacao-plataforma"
  description          = "Implantacao da plataforma pelo fornecedor, valida ate ${var.valido_ate}"
  assume_role_policy   = data.aws_iam_policy_document.confianca.json
  max_session_duration = 3600
}

resource "aws_iam_role_policy_attachment" "fornecedor" {
  for_each = var.politicas

  role       = aws_iam_role.fornecedor.name
  policy_arn = each.value
}

output "papel" {
  description = "Valor de papel_de_implantacao.arn, a informar ao fornecedor."
  value       = aws_iam_role.fornecedor.arn
}
