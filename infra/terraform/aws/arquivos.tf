# Dois baldes com bloqueio de objetos: durante a retenção, os arquivos não podem ser alterados nem
# apagados. São separados porque a retenção padrão vale para o balde inteiro.

locals {
  baldes = {
    copias = {
      dias  = var.copias.retencao_banco_dias
      anos  = null
      apaga = var.copias.descarte_banco_dias
    }
    trilha = {
      dias  = null
      anos  = var.copias.retencao_trilha_anos
      apaga = null
    }
  }
}

resource "aws_s3_bucket" "arquivos" {
  for_each = local.baldes

  bucket              = "${local.prefixo}-${each.key}-${var.conta}"
  object_lock_enabled = true

  lifecycle {
    prevent_destroy = true
  }
}

resource "aws_s3_bucket_versioning" "arquivos" {
  for_each = local.baldes

  bucket = aws_s3_bucket.arquivos[each.key].id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_object_lock_configuration" "arquivos" {
  for_each = local.baldes

  bucket = aws_s3_bucket_versioning.arquivos[each.key].bucket
  rule {
    default_retention {
      mode  = var.copias.modo
      days  = each.value.dias
      years = each.value.anos
    }
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "arquivos" {
  for_each = local.baldes

  bucket = aws_s3_bucket.arquivos[each.key].id
  rule {
    bucket_key_enabled = true
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = local.chave
    }
  }
}

resource "aws_s3_bucket_public_access_block" "arquivos" {
  for_each = local.baldes

  bucket                  = aws_s3_bucket.arquivos[each.key].id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_lifecycle_configuration" "arquivos" {
  for_each = local.baldes

  bucket = aws_s3_bucket_versioning.arquivos[each.key].bucket

  rule {
    id     = "guarda"
    status = "Enabled"
    filter {}

    # Recuperação imediata, com custo menor de armazenamento.
    transition {
      days          = 90
      storage_class = "GLACIER_IR"
    }

    abort_incomplete_multipart_upload {
      days_after_initiation = 7
    }

    # A trilha não é apagada automaticamente: o descarte depende do prazo definido pelo fundo.
    dynamic "expiration" {
      for_each = each.value.apaga == null ? [] : [each.value.apaga]
      content {
        days = expiration.value
      }
    }

    dynamic "noncurrent_version_expiration" {
      for_each = each.value.apaga == null ? [] : [30]
      content {
        noncurrent_days = noncurrent_version_expiration.value
      }
    }
  }
}

data "aws_iam_policy_document" "somente_tls" {
  for_each = local.baldes

  statement {
    sid       = "RecusaSemTLS"
    effect    = "Deny"
    actions   = ["s3:*"]
    resources = [aws_s3_bucket.arquivos[each.key].arn, "${aws_s3_bucket.arquivos[each.key].arn}/*"]
    principals {
      type        = "*"
      identifiers = ["*"]
    }
    condition {
      test     = "Bool"
      variable = "aws:SecureTransport"
      values   = ["false"]
    }
  }
}

resource "aws_s3_bucket_policy" "arquivos" {
  for_each = local.baldes

  bucket = aws_s3_bucket.arquivos[each.key].id
  policy = data.aws_iam_policy_document.somente_tls[each.key].json

  depends_on = [aws_s3_bucket_public_access_block.arquivos]
}
