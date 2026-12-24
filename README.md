# Vineflower Decompiler API

A lightweight, self-hostable **Java 21 HTTP microservice** (zero external dependencies) that decompiles `.class` files on the fly into clean Java source code using **Vineflower 1.12.0**.

Built for the Minecraft Mod RAT Scanner on **[abbezahlen.net/scanner](https://abbezahlen.net/scanner)** — open source so anyone can host their own Vineflower API for free in 2 minutes.

---

## Features

- **Zero Dependencies:** Pure Java 21 (`com.sun.net.httpserver.HttpServer`)
- **Vineflower 1.12.0:** Automatically downloaded from the official GitHub release during Docker build
- **Isolated & Safe:** Each decompilation runs in its own child process with a 15s timeout, 3 MB payload limit, and automatic temp directory cleanup
- **Optional API Key:** Protect your endpoint via `VINEFLOWER_API_KEY` (`Authorization: Bearer ...`)
- **Free-Tier Ready:** Runs for free on **Render**, **Fly.io**, **Railway**, or any Docker host

---

## API Endpoints

### `GET /health`
Health check endpoint for Render / Docker.
```json
{ "status": "ok", "engine": "vineflower-1.12.0" }
```

### `POST /decompile`
Decompiles a single base64-encoded `.class` file.

**Request (`application/json`):**
```json
{
  "className": "Example.class",
  "classBase64": "yv66vgAAAD4..."
}
```

**Response (`200 OK`):**
```json
{
  "available": true,
  "source": "public class Example {\n    ...\n}\n"
}
```

**Example with `curl`:**
```bash
B64=$(base64 -w 0 Example.class)
curl -X POST https://your-service.onrender.com/decompile \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_API_KEY" \
  -d "{\"className\":\"Example.class\",\"classBase64\":\"$B64\"}"
```

---

## Deploy for Free on Render (2 Minutes)

1. Fork or connect this repository on **[render.com](https://render.com)**.
2. Click **New + → Web Service** and select `vineflower-api`:
   - **Runtime:** `Docker`
   - **Region:** `Frankfurt` (EU) or nearest region
   - **Instance Type:** `Free`
   - *(Optional)* Add environment variable `VINEFLOWER_API_KEY`.
3. Click **Create Web Service**.
4. Point your frontend / Next.js app (e.g. on Vercel) to the service:
   - `VINEFLOWER_API_URL` = `https://<your-service>.onrender.com/decompile`
   - `VINEFLOWER_API_KEY` = *(same key as on Render, if set)*

---

## Run Locally with Docker

```bash
docker build -t vineflower-api .
docker run -p 8080:8080 -e VINEFLOWER_API_KEY=secret vineflower-api
```

---

## Credits

- Decompiler Engine: [Vineflower](https://github.com/Vineflower/vineflower) (Apache-2.0 License)
- Built for: [abbezahlen.net](https://abbezahlen.net)
