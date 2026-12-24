# Ferramentas de operação: preparação do banco, cópias de segurança, cópia da trilha e restauração.
FROM golang:1.27-trixie AS compilacao
WORKDIR /codigo
COPY go.mod go.sum ./
RUN go mod download
RUN mkdir /programas && CGO_ENABLED=0 go build -trimpath -ldflags="-s -w" -o /programas/ tool

# A versão do PostgreSQL precisa ser igual ou superior à do servidor.
FROM postgres:18-trixie
# Aplica as correções publicadas depois da imagem-base e retira um programa que não é usado aqui.
RUN apt-get update && apt-get upgrade -y && rm -rf /var/lib/apt/lists/* /usr/local/bin/gosu
COPY --from=compilacao /programas/ /usr/local/bin/
COPY --chmod=0555 *.sh /ferramentas/
# Sem arquivo de configuração: o destino das cópias vem das variáveis RCLONE_CONFIG_COPIAS_*.
ENV RCLONE_CONFIG=""
WORKDIR /trabalho
USER 10002
ENTRYPOINT []
CMD ["/bin/bash"]
