output "valores_helm" {
  description = "Valores do pacote Helm definidos por esta infraestrutura. Grave em implantacao/fundos/<fundo>/<ambiente>/infraestrutura.yaml."
  value = yamlencode({
    enderecos = var.enderecos
    identidade = {
      nomeDoFundo = var.nome_do_fundo
    }
    banco = {
      endereco     = azurerm_postgresql_flexible_server.banco.fqdn
      certificados = "azure.pem"
    }
    segredos = {
      provedor = {
        azurekv = {
          authType          = "WorkloadIdentity"
          vaultUrl          = azurerm_key_vault.principal.vault_uri
          serviceAccountRef = { name = "segredos" }
        }
      }
    }
    contas = {
      segredos = {
        anotacoes = {
          "azure.workload.identity/client-id" = azurerm_user_assigned_identity.conta["segredos"].client_id
          "azure.workload.identity/tenant-id" = var.diretorio
        }
      }
      copias = {
        anotacoes    = { "azure.workload.identity/client-id" = azurerm_user_assigned_identity.conta["copias"].client_id }
        rotulosDoPod = { "azure.workload.identity/use" = "true" }
      }
    }
    copias = {
      chavePublica  = var.chave_publica_das_copias
      destinoBanco  = azurerm_storage_container.arquivos["copias"].name
      destinoTrilha = azurerm_storage_container.arquivos["trilha"].name
      armazenamento = {
        type               = "azureblob"
        env_auth           = "true"
        account            = azurerm_storage_account.arquivos.name
        no_check_container = "true"
      }
    }
    entrada = {
      tipo               = "gateway"
      classe             = "azure-alb-external"
      certificado        = "certificado-de-entrada"
      certificadoNoCofre = "certificado-de-entrada"
      azure = {
        balanceador        = azurerm_application_load_balancer.entrada.id
        frontend           = azurerm_application_load_balancer_frontend.entrada.name
        politicaDeFirewall = azurerm_web_application_firewall_policy.entrada.id
      }
    }
    rede = {
      origensDaEntrada = azurerm_subnet.balanceador.address_prefixes
      banco            = azurerm_subnet.banco.address_prefixes
    }
  })
}

output "endereco_do_balanceador" {
  description = "Destino dos registros DNS (CNAME) da plataforma e do Keycloak."
  value       = azurerm_application_load_balancer_frontend.entrada.fully_qualified_domain_name
}

output "identidade_do_balanceador" {
  description = "Identificador usado na instalação do controlador do balanceador (implantacao/argocd)."
  value       = azurerm_user_assigned_identity.conta["balanceador"].client_id
}

output "endereco_de_saida" {
  description = "Endereço de origem das conexões feitas pela plataforma, para liberação no firewall do fundo."
  value       = azurerm_public_ip.saida.ip_address
}
