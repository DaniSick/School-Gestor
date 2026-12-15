# syntax=docker/dockerfile:1
# LedgerFlow web image: FrankenPHP (Caddy + PHP 8.4) serving Laravel.
# The same image runs the web server, the queue worker and the scheduler (see compose.yaml).

ARG PHP_IMAGE=dunglas/frankenphp:1-php8.4-alpine

############################
# 1) PHP dependencies
############################
FROM composer:2 AS vendor
WORKDIR /app
COPY composer.json composer.lock ./
RUN composer install --no-dev --no-scripts --no-autoloader --prefer-dist --no-interaction --ignore-platform-reqs
COPY . .
RUN composer dump-autoload --no-dev --optimize --classmap-authoritative --no-scripts

############################
# 2) Frontend assets
############################
FROM node:26-alpine AS assets
WORKDIR /app
COPY package.json pnpm-lock.yaml ./
# Node no longer bundles corepack: install the exact pnpm version pinned in package.json.
RUN npm install -g "$(node -p "require('./package.json').packageManager.split('+')[0]")" \
    && pnpm install --frozen-lockfile
COPY vite.config.ts tsconfig.json ./
COPY resources ./resources
RUN pnpm build

############################
# 3) Runtime
############################
FROM ${PHP_IMAGE} AS runtime

RUN install-php-extensions pdo_pgsql pdo_mysql redis opcache intl zip bcmath pcntl \
    && apk upgrade --no-cache \
    && apk add --no-cache tini

ENV SERVER_NAME=:8080 \
    XDG_CONFIG_HOME=/tmp \
    APP_ENV=production \
    APP_DEBUG=false \
    LOG_CHANNEL=stderr \
    PHP_INI_SCAN_DIR=":$PHP_INI_DIR/app.conf.d"

COPY docker/app/php.ini $PHP_INI_DIR/app.conf.d/99-ledgerflow.ini
COPY docker/app/entrypoint.sh /usr/local/bin/ledgerflow-entrypoint

WORKDIR /app
COPY --chown=www-data:www-data . .
COPY --chown=www-data:www-data --from=vendor /app/vendor ./vendor
COPY --chown=www-data:www-data --from=assets /app/public/build ./public/build

RUN rm -rf tests docker services node_modules .env .env.* \
    && mkdir -p storage/framework/{cache,sessions,views} storage/logs bootstrap/cache \
    && chown -R www-data:www-data storage bootstrap/cache \
    && chmod +x /usr/local/bin/ledgerflow-entrypoint \
    # Caddy needs these writable when running as non-root
    && chown -R www-data:www-data /data/caddy /config/caddy

USER www-data
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=3s --start-period=20s --retries=5 \
    CMD wget -qO- http://127.0.0.1:8080/up >/dev/null || exit 1

ENTRYPOINT ["/sbin/tini", "--", "ledgerflow-entrypoint"]
CMD ["frankenphp", "run", "--config", "/etc/caddy/Caddyfile"]
