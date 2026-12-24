# Modelo de variáveis de um ambiente. Copie para <fundo>-<ambiente>.tfvars, que o Git ignora.
fundo         = "exemplo"
nome_do_fundo = "Fundo de Pensão Exemplo"
ambiente      = "homologacao"
assinatura    = "00000000-0000-0000-0000-000000000000"
diretorio     = "00000000-0000-0000-0000-000000000000"

enderecos = {
  plataforma = "plataforma.hml.fundo.exemplo"
  identidade = "identidade.hml.fundo.exemplo"
}

administradores_do_cluster = ["00000000-0000-0000-0000-000000000000"]
redes_de_administracao     = ["203.0.113.10/32"]

# Gerada pelo fundo com "age-keygen". Esta é só um exemplo.
chave_publica_das_copias = "age1ql3z7hjy54pw3hyww5ayyfg7zqgvc7w3j2elw8zmrj2kg5sfn9aqmcac8p"

# Homologação com custo menor. Em produção, mantenha os valores padrão.
maquinas = {
  tamanho = "Standard_D2ds_v5"
  minimo  = 2
  maximo  = 3
}
banco = {
  classe           = "B_Standard_B2s"
  armazenamento_mb = 32768
  alta_disponib    = false
  retencao_dias    = 7
}
