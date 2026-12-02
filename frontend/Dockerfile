# O front-end é só arquivos estáticos: o Nginx serve tudo e repassa /api para o back-end.
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY . /usr/share/nginx/html
# Arquivos que não precisam ir para o site
RUN rm -f /usr/share/nginx/html/Dockerfile /usr/share/nginx/html/nginx.conf
EXPOSE 80
