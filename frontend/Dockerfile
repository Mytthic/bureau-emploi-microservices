# Step 1: build the Angular website.
FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npx ng build

# Step 2: the final image has only nginx (a small web server) and the built files.
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/bureau-emploi-frontend/browser /usr/share/nginx/html
EXPOSE 80
