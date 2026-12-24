# Certificado e firewall de aplicação do balanceador, que é criado pelo cluster a partir do pacote Helm.

resource "aws_acm_certificate" "entrada" {
  domain_name               = var.enderecos.plataforma
  subject_alternative_names = [var.enderecos.identidade]
  validation_method         = "DNS"

  lifecycle {
    create_before_destroy = true
  }
}

locals {
  # Conjuntos de regras mantidos pela AWS, na ordem de avaliação.
  regras_gerenciadas = {
    AWSManagedRulesAmazonIpReputationList = 10
    AWSManagedRulesCommonRuleSet          = 20
    AWSManagedRulesKnownBadInputsRuleSet  = 30
    AWSManagedRulesSQLiRuleSet            = 40
  }
}

resource "aws_wafv2_web_acl" "entrada" {
  name  = local.prefixo
  scope = "REGIONAL"

  default_action {
    allow {}
  }

  rule {
    name     = "limite-por-origem"
    priority = 1

    action {
      block {}
    }

    statement {
      rate_based_statement {
        limit              = var.limite_de_requisicoes
        aggregate_key_type = "IP"
      }
    }

    visibility_config {
      cloudwatch_metrics_enabled = true
      metric_name                = "limite-por-origem"
      sampled_requests_enabled   = false
    }
  }

  dynamic "rule" {
    for_each = local.regras_gerenciadas

    content {
      name     = rule.key
      priority = rule.value

      override_action {
        none {}
      }

      statement {
        managed_rule_group_statement {
          name        = rule.key
          vendor_name = "AWS"

          # A importação de participantes envia arquivos maiores que o limite desta regra; o tamanho
          # é controlado pela aplicação.
          dynamic "rule_action_override" {
            for_each = rule.key == "AWSManagedRulesCommonRuleSet" ? ["SizeRestrictions_BODY"] : []
            content {
              name = rule_action_override.value
              action_to_use {
                count {}
              }
            }
          }
        }
      }

      visibility_config {
        cloudwatch_metrics_enabled = true
        metric_name                = rule.key
        sampled_requests_enabled   = false
      }
    }
  }

  visibility_config {
    cloudwatch_metrics_enabled = true
    metric_name                = local.prefixo
    # As amostras guardariam conteúdo das requisições fora dos nossos controles.
    sampled_requests_enabled = false
  }
}

resource "aws_cloudwatch_log_group" "firewall" {
  # O prefixo "aws-waf-logs-" é exigido pela AWS.
  name              = "aws-waf-logs-${local.prefixo}"
  retention_in_days = var.retencao_logs_dias
  kms_key_id        = local.chave
}

resource "aws_wafv2_web_acl_logging_configuration" "entrada" {
  resource_arn            = aws_wafv2_web_acl.entrada.arn
  log_destination_configs = [aws_cloudwatch_log_group.firewall.arn]

  # O token de acesso não pode aparecer nos logs.
  redacted_fields {
    single_header {
      name = "authorization"
    }
  }

  redacted_fields {
    single_header {
      name = "cookie"
    }
  }
}
