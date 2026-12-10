# The web in production: the Vite build served by Caddy, which also forwards the
# API to the backend so the browser sees a single origin (D-021, D-031).
# Build from frontend/: docker build -t anden-web .

FROM node:24-alpine AS build
WORKDIR /src
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

FROM caddy:2.11-alpine
# Caddy runs as an unprivileged user; with admin and automatic HTTPS off it only
# needs somewhere to write its own state.
ENV XDG_CONFIG_HOME=/tmp/caddy XDG_DATA_HOME=/tmp/caddy
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /src/dist /srv
USER nobody
EXPOSE 8080
HEALTHCHECK --interval=60s --timeout=3s --start-period=10s --start-interval=1s \
  CMD wget -q --spider http://127.0.0.1:8080/ || exit 1
