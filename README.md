# Vineflower Decompiler API (für abbezahlen.net RAT Scanner)

Ultraleichter Java-21-Microservice (0 Dependencies) mit `vineflower-1.12.0.jar` für kostenloses Hosting auf **Render.com**.

## Kostenlos auf Render.com deployen (2 Minuten)

1. Dieses Verzeichnis in ein neues GitHub-Repo pushen (z. B. `abbezahlen/vineflower-api`).
2. Auf **https://render.com** mit GitHub einloggen → **New + → Web Service** → Repo `vineflower-api` auswählen:
   - Runtime: **Docker**
   - Region: **Frankfurt**
   - Instance Type: **Free**
   - *(Optional)* Environment Variable `VINEFLOWER_API_KEY` setzen (z. B. ein beliebiges Passwort).
3. Nach dem Deploy deine Render-URL kopieren (z. B. `https://abbezahlen-vineflower-api.onrender.com`).
4. In **Vercel (`abbezahlenmods`) → Settings → Environment Variables** eintragen:
   - `VINEFLOWER_API_URL` = `https://abbezahlen-vineflower-api.onrender.com/decompile`
   - `VINEFLOWER_API_KEY` = *(derselbe Key wie auf Render, falls gesetzt)*
5. Einmal **Redeploy** in Vercel klicken → fertig! Jetzt läuft 1:1 echtes **Vineflower 1.12.0** im Code-Viewer von `abbezahlen.net/scanner`!
