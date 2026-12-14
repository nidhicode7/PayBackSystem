# ============================================================
# Frontend Dockerfile — Multi-stage build for Vue + Vite
# ============================================================

# ---------- Stage 1: Build ----------
FROM node:20-alpine AS builder

WORKDIR /app

# Copy package files first (layer caching for dependencies)
COPY package.json package-lock.json* ./

RUN npm ci --ignore-scripts

# Copy source and build for production
COPY . .

# Set the API base URL for the build — in the Docker network, nginx
# proxies /api to the backend, so the frontend just uses "/api"
ENV VITE_API_BASE_URL=/api
ENV VITE_API_URL=/api

RUN npm run build-only

# ---------- Stage 2: Serve with nginx ----------
FROM nginx:1.27-alpine

# Remove default nginx site
RUN rm /etc/nginx/conf.d/default.conf

# Add custom nginx config
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy built assets from builder
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
