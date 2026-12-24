# Modelo de variáveis de um ambiente. Copie para <fundo>-<ambiente>.tfvars, que o Git ignora.
fundo         = "exemplo"
nome_do_fundo = "Fundo de Pensão Exemplo"
ambiente      = "homologacao"
conta         = "111122223333"

enderecos = {
  plataforma = "plataforma.hml.fundo.exemplo"
  identidade = "identidade.hml.fundo.exemplo"
}

administradores_do_cluster = ["arn:aws:iam::111122223333:role/operacao"]
redes_de_administracao     = ["203.0.113.10/32"]

# Gerada pelo fundo com "age-keygen". Esta é só um exemplo.
chave_publica_das_copias = "age1ql3z7hjy54pw3hyww5ayyfg7zqgvc7w3j2elw8zmrj2kg5sfn9aqmcac8p"

# Homologação com custo menor. Em produção, mantenha os valores padrão.
saida_por_zona = false
banco = {
  classe           = "db.t4g.medium"
  armazenamento_gb = 20
  limite_gb        = 100
  alta_disponib    = false
  retencao_dias    = 7
}
