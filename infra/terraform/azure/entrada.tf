# Application Gateway for Containers: o balanceador é criado aqui e configurado pelo pacote Helm.

resource "azurerm_application_load_balancer" "entrada" {
  name                = local.prefixo
  resource_group_name = local.grupo
  location            = local.regiao
  tags                = local.etiquetas
}

resource "azurerm_application_load_balancer_frontend" "entrada" {
  name                         = "entrada"
  application_load_balancer_id = azurerm_application_load_balancer.entrada.id
  tags                         = local.etiquetas
}

resource "azurerm_application_load_balancer_subnet_association" "entrada" {
  name                         = "entrada"
  application_load_balancer_id = azurerm_application_load_balancer.entrada.id
  subnet_id                    = azurerm_subnet.balanceador.id
  tags                         = local.etiquetas
}

resource "azurerm_web_application_firewall_policy" "entrada" {
  name                = local.prefixo
  resource_group_name = local.grupo
  location            = local.regiao
  tags                = local.etiquetas

  policy_settings {
    enabled = true
    mode    = "Prevention"
    # Compatível com o tamanho máximo das cargas de participantes, controlado pela aplicação.
    file_upload_limit_in_mb = 25

    # O token de acesso não pode aparecer nos logs.
    log_scrubbing {
      enabled = true
      rule {
        match_variable          = "RequestHeaderNames"
        selector_match_operator = "Equals"
        selector                = "Authorization"
      }
    }
  }

  custom_rules {
    name                 = "limitePorOrigem"
    priority             = 1
    rule_type            = "RateLimitRule"
    action               = "Block"
    rate_limit_duration  = "OneMin"
    rate_limit_threshold = var.limite_de_requisicoes
    group_rate_limit_by  = "ClientAddr"

    match_conditions {
      operator     = "IPMatch"
      match_values = ["0.0.0.0/0"]
      match_variables {
        variable_name = "RemoteAddr"
      }
    }
  }

  managed_rules {
    managed_rule_set {
      type    = "Microsoft_DefaultRuleSet"
      version = "2.1"
    }
    managed_rule_set {
      type    = "Microsoft_BotManagerRuleSet"
      version = "1.1"
    }
  }
}
