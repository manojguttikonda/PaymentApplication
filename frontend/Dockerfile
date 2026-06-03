# Stage 1: Build the Angular app
FROM node:20-alpine AS build
WORKDIR /app

# Install dependencies first (for docker caching efficiency)
COPY package*.json ./
RUN npm ci

# Copy sources and compile
COPY . .
RUN npm run build -- --configuration production

# Stage 2: Serve using Nginx
FROM nginx:1.25-alpine
COPY --from=build /app/dist/banking-payment-app /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
