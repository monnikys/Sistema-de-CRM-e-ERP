# Importação de participantes

A tela Cargas recebe um arquivo do sistema atual do fundo e inclui ou atualiza participantes e inscrições. É usada por administradores e por gestores sem restrição de acesso.

## Formato do arquivo

CSV separado por ponto e vírgula, com cabeçalho, em UTF-8 ou Windows-1252, com até 20 MB (`CARGA_TAMANHO_MAXIMO`). As colunas podem vir em qualquer ordem, e colunas desconhecidas são ignoradas.

| Coluna | Obrigatória | Conteúdo |
| --- | --- | --- |
| `cpf` | Sim | Com ou sem pontuação; zeros à esquerda perdidos em planilhas são recuperados |
| `nome` | Sim | Nome completo |
| `data_nascimento` | Sim | `DD/MM/AAAA` ou `AAAA-MM-DD` |
| `email` | Não | Vazio mantém o que já está cadastrado |
| `telefone` | Não | Vazio mantém o que já está cadastrado |
| `cnpb` | Sim | CNPB de um plano já cadastrado |
| `cnpj_patrocinador` | Sim | CNPJ de um patrocinador com convênio no plano |
| `matricula` | Sim | Única por plano e patrocinador |
| `situacao` | Sim | `ATIVO`, `AUTOPATROCINADO`, `BPD`, `ASSISTIDO` ou `DESLIGADO` |
| `data_inscricao` | Sim | `DD/MM/AAAA` ou `AAAA-MM-DD` |

Há um exemplo com dados fictícios em [participantes-demonstracao.csv](../local/importacao/participantes-demonstracao.csv).

## Como a carga funciona

- A pessoa é localizada pelo CPF, e a inscrição, pelo plano e patrocinador. Enviar o mesmo arquivo de novo não duplica nada.
- As regras são as mesmas do cadastro manual, como convênio vigente e plano aberto a adesões na data de inscrição.
- Cada linha é gravada separadamente: uma linha rejeitada não impede as demais.
- O processamento ocorre em segundo plano, uma carga por vez. Em um teste no ambiente local, 5.000 linhas levaram cerca de 25 segundos.
- As linhas rejeitadas aparecem com o número e o motivo, sem repetir os dados. Use "Reprocessar" se o problema estava no cadastro; se estava no arquivo, corrija-o e envie-o de novo.
- Se a aplicação cair durante uma carga, ela pode ser retomada pelo mesmo botão depois de 10 minutos sem avanço.
- Pessoas ausentes do arquivo não são alteradas nem desligadas.

## Próximos passos

O mapeamento de formatos próprios de cada fundo, como TXT posicional e XML, e o recebimento automático por SFTP ou API dependem dos sistemas usados pelo fundo piloto.
