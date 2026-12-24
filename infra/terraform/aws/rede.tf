# Três camadas por zona: pública (balanceador e saída), privada (cluster) e de dados (banco).

locals {
  zonas            = { for indice, zona in var.zonas : zona => indice }
  zonas_com_saida  = var.saida_por_zona ? local.zonas : { (var.zonas[0]) = 0 }
  redes_publicas   = { for zona, i in local.zonas : zona => cidrsubnet(var.rede, 8, i) }
  redes_de_dados   = { for zona, i in local.zonas : zona => cidrsubnet(var.rede, 8, i + 10) }
  redes_do_cluster = { for zona, i in local.zonas : zona => cidrsubnet(var.rede, 4, i + 1) }
}

resource "aws_vpc" "principal" {
  cidr_block           = var.rede
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = { Name = local.prefixo }
}

# O grupo padrão fica sem regras, para que nada dependa dele.
resource "aws_default_security_group" "padrao" {
  vpc_id = aws_vpc.principal.id
}

resource "aws_internet_gateway" "principal" {
  vpc_id = aws_vpc.principal.id

  tags = { Name = local.prefixo }
}

resource "aws_subnet" "publica" {
  for_each = local.redes_publicas

  vpc_id            = aws_vpc.principal.id
  availability_zone = each.key
  cidr_block        = each.value

  tags = {
    Name                     = "${local.prefixo}-publica-${each.key}"
    "kubernetes.io/role/elb" = "1"
  }
}

resource "aws_subnet" "cluster" {
  for_each = local.redes_do_cluster

  vpc_id            = aws_vpc.principal.id
  availability_zone = each.key
  cidr_block        = each.value

  tags = {
    Name                              = "${local.prefixo}-cluster-${each.key}"
    "kubernetes.io/role/internal-elb" = "1"
  }
}

resource "aws_subnet" "dados" {
  for_each = local.redes_de_dados

  vpc_id            = aws_vpc.principal.id
  availability_zone = each.key
  cidr_block        = each.value

  tags = { Name = "${local.prefixo}-dados-${each.key}" }
}

resource "aws_eip" "saida" {
  for_each = local.zonas_com_saida

  domain = "vpc"
  tags   = { Name = "${local.prefixo}-saida-${each.key}" }
}

resource "aws_nat_gateway" "saida" {
  for_each = local.zonas_com_saida

  allocation_id = aws_eip.saida[each.key].id
  subnet_id     = aws_subnet.publica[each.key].id
  tags          = { Name = "${local.prefixo}-${each.key}" }

  depends_on = [aws_internet_gateway.principal]
}

resource "aws_route_table" "publica" {
  vpc_id = aws_vpc.principal.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.principal.id
  }

  tags = { Name = "${local.prefixo}-publica" }
}

resource "aws_route_table_association" "publica" {
  for_each = aws_subnet.publica

  subnet_id      = each.value.id
  route_table_id = aws_route_table.publica.id
}

resource "aws_route_table" "cluster" {
  for_each = local.zonas

  vpc_id = aws_vpc.principal.id

  route {
    cidr_block     = "0.0.0.0/0"
    nat_gateway_id = aws_nat_gateway.saida[var.saida_por_zona ? each.key : var.zonas[0]].id
  }

  tags = { Name = "${local.prefixo}-cluster-${each.key}" }
}

resource "aws_route_table_association" "cluster" {
  for_each = aws_subnet.cluster

  subnet_id      = each.value.id
  route_table_id = aws_route_table.cluster[each.key].id
}

# A camada de dados não tem rota para a internet.
resource "aws_route_table" "dados" {
  vpc_id = aws_vpc.principal.id

  tags = { Name = "${local.prefixo}-dados" }
}

resource "aws_route_table_association" "dados" {
  for_each = aws_subnet.dados

  subnet_id      = each.value.id
  route_table_id = aws_route_table.dados.id
}

# As cópias chegam ao S3 sem passar pela internet.
resource "aws_vpc_endpoint" "s3" {
  vpc_id            = aws_vpc.principal.id
  service_name      = "com.amazonaws.${var.regiao}.s3"
  vpc_endpoint_type = "Gateway"
  route_table_ids   = [for tabela in aws_route_table.cluster : tabela.id]

  tags = { Name = "${local.prefixo}-s3" }
}

# Registro do tráfego da rede, para investigação de incidentes.
resource "aws_cloudwatch_log_group" "rede" {
  name              = "/${local.prefixo}/rede"
  retention_in_days = var.retencao_logs_dias
  kms_key_id        = local.chave
}

data "aws_iam_policy_document" "servico_de_fluxo" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["vpc-flow-logs.amazonaws.com"]
    }
    condition {
      test     = "StringEquals"
      variable = "aws:SourceAccount"
      values   = [var.conta]
    }
  }
}

data "aws_iam_policy_document" "gravacao_de_fluxo" {
  statement {
    actions   = ["logs:CreateLogStream", "logs:PutLogEvents", "logs:DescribeLogStreams"]
    resources = ["${aws_cloudwatch_log_group.rede.arn}:*"]
  }
}

resource "aws_iam_role" "fluxo" {
  name               = "${local.prefixo}-registro-de-rede"
  assume_role_policy = data.aws_iam_policy_document.servico_de_fluxo.json
}

resource "aws_iam_role_policy" "fluxo" {
  name   = "gravar-logs"
  role   = aws_iam_role.fluxo.id
  policy = data.aws_iam_policy_document.gravacao_de_fluxo.json
}

resource "aws_flow_log" "principal" {
  vpc_id          = aws_vpc.principal.id
  traffic_type    = "ALL"
  iam_role_arn    = aws_iam_role.fluxo.arn
  log_destination = aws_cloudwatch_log_group.rede.arn
}
