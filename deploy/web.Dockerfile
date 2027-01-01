FROM nginx:alpine
COPY --chmod=0644 deploy/default.conf /etc/nginx/conf.d/default.conf
COPY --chmod=0755 HealthcareAppFE/dist/ /usr/share/nginx/html/
