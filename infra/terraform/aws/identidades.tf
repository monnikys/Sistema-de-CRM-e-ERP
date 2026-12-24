# Permissões das contas de serviço do Kubernetes. Cada uma recebe só o que usa, sem chaves fixas.

locals {
  # As condições do IAM usam o endereço do emissor sem o protocolo.
  emissor = trimprefix(aws_eks_cluster.principal.identity[0].oidc[0].issuer, "https://")
}

# Leitura do cofre, pelo External Secrets Operator.
data "aws_iam_policy_document" "conta_segredos" {
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]
    principals {
      type        = "Federated"
      identifiers = [aws_iam_openid_connect_provider.cluster.arn]
    }
    condition {
      test     = "StringEquals"
      variable = "${local.emissor}:sub"
      values   = ["system:serviceaccount:${local.namespace}:segredos"]
    }
    condition {
      test     = "StringEquals"
      variable = "${local.emissor}:aud"
      values   = ["sts.amazonaws.com"]
    }
  }
}

data "aws_iam_policy_document" "leitura_dos_segredos" {
  statement {
    actions = ["secretsmanager:GetSecretValue", "secretsmanager:DescribeSecret"]
    resources = concat(
      [for segredo in aws_secretsmanager_secret.ambiente : segredo.arn],
      [aws_db_instance.banco.master_user_secret[0].secret_arn],
    )
  }

  statement {
    actions   = ["kms:Decrypt"]
    resources = [local.chave]
    condition {
      test     = "StringEquals"
      variable = "kms:ViaService"
      values   = ["secretsmanager.${var.regiao}.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "segredos" {
  name               = "${local.prefixo}-segredos"
  assume_role_policy = data.aws_iam_policy_document.conta_segredos.json
}

resource "aws_iam_role_policy" "segredos" {
  name   = "ler-segredos"
  role   = aws_iam_role.segredos.id
  policy = data.aws_iam_policy_document.leitura_dos_segredos.json
}

# Gravação das cópias e coleta de logs, pela identidade de pods do EKS.
data "aws_iam_policy_document" "conta_de_pod" {
  statement {
    actions = ["sts:AssumeRole", "sts:TagSession"]
    principals {
      type        = "Service"
      identifiers = ["pods.eks.amazonaws.com"]
    }
    condition {
      test     = "StringEquals"
      variable = "aws:SourceAccount"
      values   = [var.conta]
    }
  }
}

# Sem permissão de apagar, de mudar a retenção ou de contornar o bloqueio.
data "aws_iam_policy_document" "gravacao_das_copias" {
  statement {
    actions   = ["s3:PutObject", "s3:GetObject", "s3:AbortMultipartUpload"]
    resources = [for balde in aws_s3_bucket.arquivos : "${balde.arn}/*"]
  }

  statement {
    actions   = ["s3:ListBucket"]
    resources = [for balde in aws_s3_bucket.arquivos : balde.arn]
  }

  statement {
    actions   = ["kms:GenerateDataKey", "kms:Decrypt"]
    resources = [local.chave]
    condition {
      test     = "StringEquals"
      variable = "kms:ViaService"
      values   = ["s3.${var.regiao}.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "copias" {
  name               = "${local.prefixo}-copias"
  assume_role_policy = data.aws_iam_policy_document.conta_de_pod.json
}

resource "aws_iam_role_policy" "copias" {
  name   = "gravar-copias"
  role   = aws_iam_role.copias.id
  policy = data.aws_iam_policy_document.gravacao_das_copias.json
}

resource "aws_eks_pod_identity_association" "copias" {
  cluster_name    = aws_eks_cluster.principal.name
  namespace       = local.namespace
  service_account = "copias"
  role_arn        = aws_iam_role.copias.arn
}
