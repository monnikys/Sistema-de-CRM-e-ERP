output "valores_helm" {
  description = "Valores do pacote Helm definidos por esta infraestrutura. Grave em implantacao/fundos/<fundo>/<ambiente>/infraestrutura.yaml."
  value = yamlencode({
    enderecos = var.enderecos
    identidade = {
      nomeDoFundo = var.nome_do_fundo
    }
    banco = {
      endereco     = aws_db_instance.banco.address
      certificados = "aws-${var.regiao}.pem"
    }
    segredos = {
      provedor = {
        aws = {
          service = "SecretsManager"
          region  = var.regiao
          auth    = { jwt = { serviceAccountRef = { name = "segredos" } } }
        }
      }
      nomes = merge(
        { for nome, segredo in aws_secretsmanager_secret.ambiente : nome => segredo.name },
        { administradorBanco = aws_db_instance.banco.master_user_secret[0].secret_arn },
      )
    }
    contas = {
      segredos = { anotacoes = { "eks.amazonaws.com/role-arn" = aws_iam_role.segredos.arn } }
    }
    copias = {
      chavePublica  = var.chave_publica_das_copias
      destinoBanco  = aws_s3_bucket.arquivos["copias"].id
      destinoTrilha = aws_s3_bucket.arquivos["trilha"].id
      armazenamento = {
        type                   = "s3"
        provider               = "AWS"
        env_auth               = "true"
        region                 = var.regiao
        server_side_encryption = "aws:kms"
        sse_kms_key_id         = local.chave
        no_check_bucket        = "true"
      }
    }
    entrada = {
      tipo   = "ingress"
      classe = "plataforma"
      anotacoes = {
        "alb.ingress.kubernetes.io/listen-ports"  = jsonencode([{ HTTP = 80 }, { HTTPS = 443 }])
        "alb.ingress.kubernetes.io/ssl-redirect"  = "443"
        "alb.ingress.kubernetes.io/wafv2-acl-arn" = aws_wafv2_web_acl.entrada.arn
      }
      aws = {
        criarClasse     = true
        certificados    = [aws_acm_certificate.entrada.arn]
        redesPermitidas = var.redes_dos_usuarios
      }
    }
    rede = {
      origensDaEntrada = values(local.redes_publicas)
      banco            = values(local.redes_de_dados)
      dns              = ["${cidrhost(local.rede_de_servicos, 10)}/32"]
    }
  })
}

output "validacao_do_certificado" {
  description = "Registros DNS que comprovam a posse dos endereços."
  value = [for opcao in aws_acm_certificate.entrada.domain_validation_options : {
    nome  = opcao.resource_record_name
    tipo  = opcao.resource_record_type
    valor = opcao.resource_record_value
  }]
}

output "cluster" {
  description = "Nome do cluster, para \"aws eks update-kubeconfig\"."
  value       = aws_eks_cluster.principal.name
}
