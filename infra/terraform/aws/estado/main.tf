# Balde que guarda o estado do Terraform de uma conta. É aplicado uma vez por conta, antes do
# ambiente, com estado local.

terraform {
  required_version = ">= 1.15"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

variable "conta" {
  description = "Número da conta AWS."
  type        = string
}

variable "regiao" {
  description = "Região da AWS."
  type        = string
  default     = "sa-east-1"
}

provider "aws" {
  region              = var.regiao
  allowed_account_ids = [var.conta]
}

resource "aws_kms_key" "estado" {
  description         = "Estado do Terraform"
  enable_key_rotation = true
}

resource "aws_s3_bucket" "estado" {
  bucket = "estado-terraform-${var.conta}"

  lifecycle {
    prevent_destroy = true
  }
}

resource "aws_s3_bucket_versioning" "estado" {
  bucket = aws_s3_bucket.estado.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "estado" {
  bucket = aws_s3_bucket.estado.id
  rule {
    bucket_key_enabled = true
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = aws_kms_key.estado.arn
    }
  }
}

resource "aws_s3_bucket_public_access_block" "estado" {
  bucket                  = aws_s3_bucket.estado.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

output "balde" {
  description = "Valor de \"bucket\" na configuração do estado."
  value       = aws_s3_bucket.estado.id
}
