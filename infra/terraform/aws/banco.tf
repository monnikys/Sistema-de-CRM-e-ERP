resource "aws_db_subnet_group" "banco" {
  name       = local.prefixo
  subnet_ids = [for rede in aws_subnet.dados : rede.id]
}

resource "aws_security_group" "banco" {
  name        = "${local.prefixo}-banco"
  description = "PostgreSQL, acessado apenas pelo cluster"
  vpc_id      = aws_vpc.principal.id

  tags = { Name = "${local.prefixo}-banco" }
}

resource "aws_vpc_security_group_ingress_rule" "banco" {
  security_group_id            = aws_security_group.banco.id
  description                  = "Pods e nos do cluster"
  referenced_security_group_id = aws_eks_cluster.principal.vpc_config[0].cluster_security_group_id
  from_port                    = 5432
  to_port                      = 5432
  ip_protocol                  = "tcp"
}

resource "aws_db_parameter_group" "banco" {
  name   = "${local.prefixo}-pg18"
  family = "postgres18"

  # Recusa conexões sem TLS.
  parameter {
    name  = "rds.force_ssl"
    value = "1"
  }

  # Os comandos podem conter dados pessoais; a trilha da aplicação registra os acessos.
  parameter {
    name  = "log_statement"
    value = "none"
  }

  parameter {
    name  = "log_parameter_max_length"
    value = "0"
  }

  parameter {
    name  = "log_parameter_max_length_on_error"
    value = "0"
  }

  lifecycle {
    create_before_destroy = true
  }
}

resource "aws_cloudwatch_log_group" "banco" {
  for_each = toset(["postgresql", "upgrade"])

  name              = "/aws/rds/instance/${local.prefixo}/${each.key}"
  retention_in_days = var.retencao_logs_dias
  kms_key_id        = local.chave
}

resource "aws_db_instance" "banco" {
  identifier     = local.prefixo
  engine         = "postgres"
  engine_version = "18"
  instance_class = var.banco.classe

  storage_type          = "gp3"
  allocated_storage     = var.banco.armazenamento_gb
  max_allocated_storage = var.banco.limite_gb
  storage_encrypted     = true
  kms_key_id            = local.chave

  # O RDS cria, guarda no Secrets Manager e troca a senha do administrador.
  username                      = "administrador"
  manage_master_user_password   = true
  master_user_secret_kms_key_id = local.chave

  db_subnet_group_name   = aws_db_subnet_group.banco.name
  vpc_security_group_ids = [aws_security_group.banco.id]
  parameter_group_name   = aws_db_parameter_group.banco.name
  publicly_accessible    = false
  multi_az               = var.banco.alta_disponib
  ca_cert_identifier     = "rds-ca-rsa2048-g1"

  # Restauração para qualquer instante dentro da retenção. Horários em UTC.
  backup_retention_period  = var.banco.retencao_dias
  backup_window            = "06:00-07:00"
  maintenance_window       = "sun:07:30-sun:08:30"
  copy_tags_to_snapshot    = true
  delete_automated_backups = false

  auto_minor_version_upgrade      = true
  performance_insights_enabled    = true
  performance_insights_kms_key_id = local.chave
  enabled_cloudwatch_logs_exports = ["postgresql", "upgrade"]

  deletion_protection       = true
  skip_final_snapshot       = false
  final_snapshot_identifier = "${local.prefixo}-final"

  depends_on = [aws_cloudwatch_log_group.banco]
}

# Cópia opcional em outra região. Fora do Brasil, é transferência internacional de dados (LGPD,
# art. 33) e precisa da concordância do fundo.
resource "aws_kms_key" "recuperacao" {
  count = var.copias.regiao_de_recuperacao == null ? 0 : 1

  region                  = var.copias.regiao_de_recuperacao
  description             = "Cópias do banco do ambiente ${local.prefixo}"
  enable_key_rotation     = true
  deletion_window_in_days = 30
}

resource "aws_db_instance_automated_backups_replication" "banco" {
  count = var.copias.regiao_de_recuperacao == null ? 0 : 1

  region                 = var.copias.regiao_de_recuperacao
  source_db_instance_arn = aws_db_instance.banco.arn
  kms_key_id             = aws_kms_key.recuperacao[0].arn
  retention_period       = var.banco.retencao_dias
}
