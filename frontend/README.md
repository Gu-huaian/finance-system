# 一笔前端

Vue 3 + Vite web client for the finance system.

## Connect to the Spring Boot backend

The app sends requests to `/api` by default. In development, Vite proxies that path to `http://localhost:8080`.

1. Start the backend and make sure its API and database are available.
2. Copy `.env.example` to `.env.development.local` if you need to change settings.
3. Set `VITE_API_PROXY_TARGET` to the backend origin, for example `http://localhost:8080`, then run `npm run dev`.

The real backend is the default. During development, set `VITE_API_MODE=mock` to use the in-memory demo API intentionally. Restart Vite after changing environment variables.

`VITE_API_BASE_URL` can be set when the deployed frontend should call a full API base URL directly instead of `/api`.

## Commands

```sh
npm install
npm run dev
npm run build
```
