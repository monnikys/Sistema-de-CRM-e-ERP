run "nome_de_producao" {
  command = plan
  variables {
    fundo     = "exemplo"
    ambiente  = "producao"
    etiquetas = { centro_de_custo = "123" }
  }
  assert {
    condition     = output.prefixo == "exemplo-prd" && output.etiquetas.fundo == "exemplo" && output.etiquetas.centro_de_custo == "123"
    error_message = "O prefixo e as etiquetas devem seguir a convenção."
  }
}

run "recusa_ambiente_desconhecido" {
  command = plan
  variables {
    fundo    = "exemplo"
    ambiente = "teste"
  }
  expect_failures = [var.ambiente]
}
