# Chave exclusiva do fundo: cifra o banco, os segredos, as cópias, os logs e os Secrets do cluster.
# Se o fundo trouxer a própria chave, ela precisa ter as mesmas permissões da política abaixo.

data "aws_iam_policy_document" "chave" {
  statement {
    sid       = "AdministracaoPelaConta"
    actions   = ["kms:*"]
    resources = ["*"]
    principals {
      type        = "AWS"
      identifiers = ["arn:${data.aws_partition.atual.partition}:iam::${var.conta}:root"]
    }
  }

  statement {
    sid       = "LogsDoCloudWatch"
    actions   = ["kms:Encrypt*", "kms:Decrypt*", "kms:ReEncrypt*", "kms:GenerateDataKey*", "kms:Describe*"]
    resources = ["*"]
    principals {
      type        = "Service"
      identifiers = ["logs.${var.regiao}.amazonaws.com"]
    }
    condition {
      test     = "ArnLike"
      variable = "kms:EncryptionContext:aws:logs:arn"
      values   = ["arn:${data.aws_partition.atual.partition}:logs:${var.regiao}:${var.conta}:log-group:*"]
    }
  }
}

resource "aws_kms_key" "fundo" {
  count = var.chave_do_fundo == null ? 1 : 0

  description             = "Dados do ambiente ${local.prefixo}"
  enable_key_rotation     = true
  deletion_window_in_days = 30
  policy                  = data.aws_iam_policy_document.chave.json
}

resource "aws_kms_alias" "fundo" {
  count = var.chave_do_fundo == null ? 1 : 0

  name          = "alias/${local.prefixo}"
  target_key_id = aws_kms_key.fundo[0].key_id
}

locals {
  chave = var.chave_do_fundo == null ? aws_kms_key.fundo[0].arn : var.chave_do_fundo
}
