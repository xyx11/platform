FROM nginx:1.27-alpine

COPY mp-vue/dist/ /usr/share/nginx/html/
COPY deploy/k8s/nginx.conf /etc/nginx/conf.d/default.conf
RUN chmod -R a+rX /usr/share/nginx/html

EXPOSE 80
