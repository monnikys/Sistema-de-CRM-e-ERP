# EKS no modo automático: a AWS cuida das máquinas, dos discos, do balanceador e das atualizações.

data "aws_iam_policy_document" "servico_do_cluster" {
  statement {
    actions = ["sts:AssumeRole", "sts:TagSession"]
    principals {
      type        = "Service"
      identifiers = ["eks.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "cluster" {
  name               = "${local.prefixo}-cluster"
  assume_role_policy = data.aws_iam_policy_document.servico_do_cluster.json
}

resource "aws_iam_role_policy_attachment" "cluster" {
  for_each = toset([
    "AmazonEKSClusterPolicy",
    "AmazonEKSComputePolicy",
    "AmazonEKSBlockStoragePolicy",
    "AmazonEKSLoadBalancingPolicy",
    "AmazonEKSNetworkingPolicy",
  ])

  role       = aws_iam_role.cluster.name
  policy_arn = "arn:${data.aws_partition.atual.partition}:iam::aws:policy/${each.key}"
}

data "aws_iam_policy_document" "servico_das_maquinas" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ec2.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "maquinas" {
  name               = "${local.prefixo}-maquinas"
  assume_role_policy = data.aws_iam_policy_document.servico_das_maquinas.json
}

resource "aws_iam_role_policy_attachment" "maquinas" {
  for_each = toset(["AmazonEKSWorkerNodeMinimalPolicy", "AmazonEC2ContainerRegistryPullOnly"])

  role       = aws_iam_role.maquinas.name
  policy_arn = "arn:${data.aws_partition.atual.partition}:iam::aws:policy/${each.key}"
}

resource "aws_cloudwatch_log_group" "cluster" {
  # Nome definido pelo EKS; criado antes para já nascer cifrado e com retenção.
  name              = "/aws/eks/${local.prefixo}/cluster"
  retention_in_days = var.retencao_logs_dias
  kms_key_id        = local.chave
}

resource "aws_eks_cluster" "principal" {
  name     = local.prefixo
  version  = var.versao_kubernetes
  role_arn = aws_iam_role.cluster.arn

  bootstrap_self_managed_addons = false
  deletion_protection           = var.ambiente == "producao"
  enabled_cluster_log_types     = ["api", "audit", "authenticator", "controllerManager", "scheduler"]

  access_config {
    authentication_mode                         = "API"
    bootstrap_cluster_creator_admin_permissions = false
  }

  compute_config {
    enabled       = true
    node_pools    = ["general-purpose", "system"]
    node_role_arn = aws_iam_role.maquinas.arn
  }

  kubernetes_network_config {
    service_ipv4_cidr = local.rede_de_servicos
    elastic_load_balancing {
      enabled = true
    }
  }

  storage_config {
    block_storage {
      enabled = true
    }
  }

  encryption_config {
    resources = ["secrets"]
    provider {
      key_arn = local.chave
    }
  }

  # Evita a cobrança do suporte estendido; as atualizações precisam ser feitas dentro do prazo.
  upgrade_policy {
    support_type = "STANDARD"
  }

  vpc_config {
    subnet_ids              = [for rede in aws_subnet.cluster : rede.id]
    endpoint_private_access = true
    endpoint_public_access  = length(var.redes_de_administracao) > 0
    public_access_cidrs     = length(var.redes_de_administracao) > 0 ? var.redes_de_administracao : null
  }

  depends_on = [
    aws_iam_role_policy_attachment.cluster,
    aws_cloudwatch_log_group.cluster,
  ]
}

locals {
  rede_de_servicos = "172.20.0.0/16"
}

resource "aws_eks_access_entry" "administrador" {
  for_each = var.administradores_do_cluster

  cluster_name  = aws_eks_cluster.principal.name
  principal_arn = each.value
}

resource "aws_eks_access_policy_association" "administrador" {
  for_each = var.administradores_do_cluster

  cluster_name  = aws_eks_cluster.principal.name
  principal_arn = aws_eks_access_entry.administrador[each.key].principal_arn
  policy_arn    = "arn:${data.aws_partition.atual.partition}:eks::aws:cluster-access-policy/AmazonEKSClusterAdminPolicy"

  access_scope {
    type = "cluster"
  }
}

# Emissor de identidades do cluster, usado pela conta de serviço que lê o cofre de segredos.
resource "aws_iam_openid_connect_provider" "cluster" {
  url            = aws_eks_cluster.principal.identity[0].oidc[0].issuer
  client_id_list = ["sts.amazonaws.com"]
}
