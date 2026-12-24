# Interface web: compila com Node.js e serve os arquivos com nginx sem privilégios.
FROM node:22-alpine AS compilacao
WORKDIR /codigo
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# Variante sem os módulos opcionais do nginx, que não são usados.
FROM nginx:1.30-alpine-slim
# Aplica as correções de segurança publicadas depois da imagem-base.
RUN apk upgrade --no-cache
# Só estas variáveis são substituídas; as do próprio nginx, como $uri, ficam intactas.
ENV NGINX_ENVSUBST_FILTER="^IDENTIDADE_" \
    IDENTIDADE_URL="http://localhost:8180" \
    IDENTIDADE_REALM="fundo-demonstracao" \
    IDENTIDADE_CLIENTE="frontend-web"
COPY servidor/nginx.conf /etc/nginx/nginx.conf
COPY servidor/padrao.conf.template /etc/nginx/templates/default.conf.template
COPY --from=compilacao /codigo/dist /usr/share/nginx/html
# A configuração é gerada na inicialização, sem privilégios.
RUN chown -R nginx /etc/nginx/conf.d
USER 101
EXPOSE 8080
