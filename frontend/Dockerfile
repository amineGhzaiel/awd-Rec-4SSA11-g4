FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM node:22-alpine
WORKDIR /app
COPY serve.mjs gateways.mjs ./
COPY --from=build /app/dist ./dist
ENV GATEWAY_IN_DOCKER=true
EXPOSE 4205
USER node
CMD ["node", "serve.mjs"]
