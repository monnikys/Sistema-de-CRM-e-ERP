# Logs dos contêineres no CloudWatch. De lá, uma assinatura pode levá-los ao SIEM do fundo.

resource "aws_iam_role" "observabilidade" {
  name               = "${local.prefixo}-observabilidade"
  assume_role_policy = data.aws_iam_policy_document.conta_de_pod.json
}

resource "aws_iam_role_policy_attachment" "observabilidade" {
  role       = aws_iam_role.observabilidade.name
  policy_arn = "arn:${data.aws_partition.atual.partition}:iam::aws:policy/CloudWatchAgentServerPolicy"
}

resource "aws_cloudwatch_log_group" "conteineres" {
  # Nomes definidos pelo complemento do EKS; criados antes para já nascerem cifrados e com retenção.
  for_each = toset(["application", "dataplane", "host", "performance"])

  name              = "/aws/containerinsights/${local.prefixo}/${each.key}"
  retention_in_days = var.retencao_logs_dias
  kms_key_id        = local.chave
}

resource "aws_eks_addon" "observabilidade" {
  cluster_name = aws_eks_cluster.principal.name
  addon_name   = "amazon-cloudwatch-observability"

  pod_identity_association {
    role_arn        = aws_iam_role.observabilidade.arn
    service_account = "cloudwatch-agent"
  }

  depends_on = [aws_cloudwatch_log_group.conteineres]
}
