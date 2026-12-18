FROM node:24-bookworm-slim AS build
WORKDIR /ui
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM caddy:2-alpine
COPY --from=build /ui/dist /srv
COPY Caddyfile /etc/caddy/Caddyfile
HEALTHCHECK --interval=15s --timeout=5s CMD wget -q -O /dev/null http://127.0.0.1:8090/index.html || exit 1
