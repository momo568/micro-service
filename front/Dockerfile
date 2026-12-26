# ------------------------------------------------------------
# L'HISTOIRE : on met les pages web dans une boite avec nginx, un petit serveur web.
#   Pas de compilation : ce sont des fichiers HTML, CSS et JavaScript.
# ------------------------------------------------------------
FROM nginx:1.28-alpine
# Les reglages de nginx : les pages, et le chemin vers la Gateway
COPY nginx.conf /etc/nginx/conf.d/default.conf
# Les pages web
COPY site /usr/share/nginx/html
# Le port du site
EXPOSE 80
