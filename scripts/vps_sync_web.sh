#!/usr/bin/env bash
# ==============================================================================
# Apexsions VPS Direct Pull Sync (GitHub -> /var/www/azuriom)
# Jalankan langsung di VPS Nevacloud (160.19.166.100) agar website ditarik dari GitHub
# tanpa memakai kuota upload laptop developer.
# ==============================================================================
set -euo pipefail

REPO_URL="${APEXSIONS_REPO_URL:-https://github.com/Nueeva/Apexsions.git}"
BRANCH="${APEXSIONS_BRANCH:-main}"
CACHE_DIR="/opt/apexsions-repo"
WEB_ROOT="/var/www/azuriom"

echo "[1/4] Syncing Website/ from GitHub (${BRANCH}) into ${CACHE_DIR}..."
if [ ! -d "${CACHE_DIR}/.git" ]; then
  git clone --depth=1 --filter=blob:none --sparse --branch "${BRANCH}" "${REPO_URL}" "${CACHE_DIR}"
  git -C "${CACHE_DIR}" sparse-checkout set Website scripts
else
  git -C "${CACHE_DIR}" fetch origin "${BRANCH}" --depth=1
  git -C "${CACHE_DIR}" reset --hard "origin/${BRANCH}"
fi

echo "[2/4] Syncing theme, public assets, and apexsions-bridge into ${WEB_ROOT}..."
rsync -av --delete "${CACHE_DIR}/Website/themes/apexsions/" "${WEB_ROOT}/themes/apexsions/"
if [ -L "${WEB_ROOT}/public/assets/themes/apexsions" ]; then
  echo "Public theme assets path is a symlink -> already updated via themes/apexsions/assets/."
else
  mkdir -p "${WEB_ROOT}/public/assets/themes/apexsions"
  rsync -av --delete "${CACHE_DIR}/Website/themes/apexsions/assets/" "${WEB_ROOT}/public/assets/themes/apexsions/"
  chown -R www-data:www-data "${WEB_ROOT}/public/assets/themes/apexsions"
fi
rsync -av --delete "${CACHE_DIR}/Website/plugins/apexsions-bridge/" "${WEB_ROOT}/plugins/apexsions-bridge/"

echo "[3/4] Clearing Laravel/Azuriom caches and fixing permissions..."
cd "${WEB_ROOT}"
php artisan view:clear
php artisan cache:clear
php artisan config:clear
php artisan route:clear
chown -R www-data:www-data \
  "${WEB_ROOT}/themes/apexsions" \
  "${WEB_ROOT}/plugins/apexsions-bridge" \
  "${WEB_ROOT}/storage" \
  "${WEB_ROOT}/bootstrap/cache"

echo "[4/4] Reloading PHP-FPM and Nginx..."
systemctl reload php8.3-fpm || systemctl restart php8.3-fpm
systemctl reload nginx || systemctl restart nginx
echo "DONE: Website synced cleanly from GitHub (${BRANCH} @ $(git -C "${CACHE_DIR}" rev-parse --short HEAD))."
