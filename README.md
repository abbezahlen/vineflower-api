# Vineflower Decompiler API

Ultraleichter, self-hostbarer **Java-21 HTTP-Microservice** (0 externe Dependencies), der `.class`-Dateien on-the-fly mit **Vineflower 1.12.0** in sauberen Java-Quellcode dekompiliert.

Entwickelt für den **RAT Scanner auf [abbezahlen.net/scanner](https://abbezahlen.net/scanner)** — komplett Open Source, damit jeder seine eigene Vineflower-API in 2 Minuten kostenlos hosten kann.

---

## Features

- **Zero Dependencies:** Reines Java 21 (`com.sun.net.httpserver.HttpServer`)
- **Vineflower 1.12.0:** Wird automatisch beim Docker-Build vom offiziellen GitHub-Release geladen
- **Isoliert & sicher:** Jede Dekompilierung läuft in einem eigenen Prozess mit 15s Timeout, 3 MB Payload-Limit und automatischer Temp-Ordner-Bereinigung
- **Optionaler API-Key:** Schutz über `VINEFLOWER_API_KEY` (`Authorization: Bearer ...`)
- **Free-Tier ready:** Läuft kostenlos auf **Render.com**, **Fly.io**, **Railway** oder jedem Docker-Host

---

## API-Endpunkte

### `GET /health`
Health-Check für Render / Docker.
```json
{ "status": "ok", "engine": "vineflower-1.12.0" }
```

### `POST /decompile`
Dekompilierung einer einzelnen `.class`-Datei (Base64-kodiert).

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

**Beispiel mit `curl`:**
```bash
B64=$(base64 -w 0 Example.class)
curl -X POST https://deine-api.onrender.com/decompile \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer DEIN_API_KEY" \
  -d "{\"className\":\"Example.class\",\"classBase64\":\"$B64\"}"
```

---

## Kostenlos auf Render.com deployen (2 Minuten)

1. Dieses Repo forken oder direkt verbinden auf **[render.com](https://render.com)**.
2. **New + → Web Service** → `vineflower-api` auswählen:
   - **Runtime:** `Docker`
   - **Region:** `Frankfurt` (EU)
   - **Instance Type:** `Free`
   - *(Optional)* Environment Variable `VINEFLOWER_API_KEY` setzen.
3. **Create Web Service** klicken.
4. Danach in deinem Next.js / Vercel-Projekt eintragen:
   - `VINEFLOWER_API_URL` = `https://<dein-service>.onrender.com/decompile`
   - `VINEFLOWER_API_KEY` = *(derselbe Key wie auf Render, falls gesetzt)*

---

## Lokal mit Docker starten

```bash
docker build -t vineflower-api .
docker run -p 8080:8080 -e VINEFLOWER_API_KEY=geheim vineflower-api
```

---

## Credits

- Decompiler Engine: [Vineflower](https://github.com/Vineflower/vineflower) (Apache-2.0 License)
- Projekt & Community: [abbezahlen.net](https://abbezahlen.net)
