# Stage 1: Build Angular SPA
FROM node:24-alpine AS builder
WORKDIR /build

COPY package.json package-lock.json* ./
RUN npm ci || npm install

COPY . .
RUN npm run build -- --configuration=production

# Stage 2: Serve static files via Nginx
FROM nginx:1.27-alpine AS runtime
COPY --from=builder /build/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
