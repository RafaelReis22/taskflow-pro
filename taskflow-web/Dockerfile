# ==================== BUILD STAGE ====================
FROM node:22-alpine AS builder

WORKDIR /app

# Instala dependências (camada cacheável se package-lock não mudar)
COPY package.json package-lock.json ./
RUN npm ci --prefer-offline

# Copia código e gera build de produção
COPY . .
RUN npm run build

# ==================== RUNTIME STAGE ====================
FROM node:22-alpine AS runtime

# Segurança: usuário não-root
RUN addgroup -S nodejs && adduser -S nextjs -G nodejs

WORKDIR /app

# Output standalone do Next.js (inclui server.js + node_modules mínimos)
COPY --from=builder --chown=nextjs:nodejs /app/.next/standalone ./
COPY --from=builder --chown=nextjs:nodejs /app/.next/static ./.next/static
COPY --from=builder --chown=nextjs:nodejs /app/public ./public

USER nextjs

ENV NODE_ENV=production \
    PORT=3000 \
    HOSTNAME=0.0.0.0

EXPOSE 3000

HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD wget -qO- http://localhost:3000/api/health | grep -q '"status":"UP"' || exit 1

CMD ["node", "server.js"]
