# Implantação

Tudo o que transforma o código em um ambiente em funcionamento. A infraestrutura de nuvem está em [infra/terraform](../infra/terraform/LEIAME.md); o passo a passo completo, em [Implantação em nuvem](../docs/implantacao-em-nuvem.md).

| Pasta | Conteúdo |
| --- | --- |
| [`helm/plataforma`](helm/LEIAME.md) | Pacote único, usado na AWS e no Azure |
| `argocd/` | Projetos, registros e componentes de terceiros do Argo CD, que busca as versões de dentro do ambiente |
| `fundos/` | Exemplos da configuração de cada ambiente. A real fica em um repositório do fundo |
| `ferramentas/` | Imagem com os programas de preparação do banco, cópia e restauração |
| `testes/` | Conferência do pacote e teste completo em um cluster descartável |

## Testar

Com Docker, `helm`, `kubectl` e `openssl` instalados:

```bash
# Confere o pacote com os exemplos, sem cluster
implantacao/testes/validar-pacote.sh

# Gera as imagens e implanta tudo em um cluster local descartável
docker build -t plataforma.teste/backend:teste backend
docker build -t plataforma.teste/frontend:teste frontend
docker build -t plataforma.teste/ferramentas:teste implantacao/ferramentas
docker pull postgres:18-alpine && docker pull keycloak/keycloak:26.8.4
implantacao/testes/cluster-local.sh
```

O teste no cluster confere migrações, rotas expostas, login na API, isolamento de rede, cópia, restauração e a troca para o banco restaurado. A esteira de integração o repete a cada envio.

## Publicar uma versão

1. Atualize a `main` e confirme que a esteira passou.
2. Crie a etiqueta: `git tag v0.1.0 && git push origin v0.1.0`.

A esteira de publicação repete os testes, recusa imagens com vulnerabilidades altas ou críticas já corrigidas pelos fabricantes, assina as imagens e o pacote e os envia ao registro. O pacote publicado aponta cada imagem pelo resumo (sha256), e não por etiqueta.

### Chave de assinatura

É criada uma única vez, por quem responde pelo produto:

```bash
cosign generate-key-pair
```

- `cosign.key` e a senha vão para os segredos `CHAVE_DE_ASSINATURA` e `SENHA_DA_CHAVE_DE_ASSINATURA` do ambiente `publicacao`, no GitHub. Guarde uma cópia em cofre e nunca a grave no repositório.
- `cosign.pub` é gravada em `implantacao/assinatura.pub` e copiada para `argocd/complementos/comum/politica-de-imagens.yaml`.

Sem a chave, a publicação para antes de enviar qualquer coisa. As assinaturas não são gravadas no registro público de transparência: ele exporia o nome do projeto e obrigaria o ambiente do fundo a acessar a internet para conferir cada imagem.
