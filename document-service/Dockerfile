FROM node:24-alpine

WORKDIR /app

COPY package*.json ./

RUN npm install --omit=dev

COPY . .

ENV DB_HOST=devops-db
ENV DB_PORT=3306
ENV DB_NAME=document_service

EXPOSE 8084

CMD ["node", "server.js"]
