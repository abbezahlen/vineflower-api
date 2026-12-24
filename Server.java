import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class Server {
    private static final String API_KEY = System.getenv("VINEFLOWER_API_KEY");
    private static final Pattern CLASS_NAME_PATTERN =
        Pattern.compile("\"className\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern CLASS_B64_PATTERN =
        Pattern.compile("\"classBase64\"\\s*:\\s*\"([A-Za-z0-9+/=\\r\\n]+)\"");

    private static final Object DECOMPILE_LOCK = new Object();
    private static Method vineflowerMain;

    public static void main(String[] args) throws Exception {
        // Vineflower einmalig beim Start in der JVM laden (kein langsamer JVM-Neustart pro Request!)
        Class<?> vfClass = Class.forName(
            "org.jetbrains.java.decompiler.main.decompiler.ConsoleDecompiler"
        );
        vineflowerMain = vfClass.getMethod("main", String[].class);

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.setExecutor(Executors.newFixedThreadPool(4));

        server.createContext("/health", exchange -> {
            sendJson(exchange, 200, "{\"status\":\"ok\",\"engine\":\"vineflower-1.12.0-inprocess\"}");
        });

        server.createContext("/decompile", Server::handleDecompile);
        server.createContext("/", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleDecompile(exchange);
            } else {
                sendJson(exchange, 200, "{\"status\":\"ok\",\"endpoint\":\"POST /decompile\"}");
            }
        });

        server.start();
        System.out.println("Vineflower In-Process API listening on port " + port);
    }

    private static void handleDecompile(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"available\":false,\"error\":\"Method not allowed\"}");
            return;
        }

        if (API_KEY != null && !API_KEY.isBlank()) {
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            if (!("Bearer " + API_KEY).equals(auth)) {
                sendJson(exchange, 401, "{\"available\":false,\"error\":\"Unauthorized\"}");
                return;
            }
        }

        byte[] rawBody = exchange.getRequestBody().readAllBytes();
        if (rawBody.length == 0 || rawBody.length > 3_000_000) {
            sendJson(exchange, 400, "{\"available\":false,\"error\":\"Invalid payload size\"}");
            return;
        }

        String body = new String(rawBody, StandardCharsets.UTF_8);
        Matcher b64Matcher = CLASS_B64_PATTERN.matcher(body);
        if (!b64Matcher.find()) {
            sendJson(exchange, 400, "{\"available\":false,\"error\":\"Missing classBase64\"}");
            return;
        }

        String rawName = "Target.class";
        Matcher nameMatcher = CLASS_NAME_PATTERN.matcher(body);
        if (nameMatcher.find() && !nameMatcher.group(1).isBlank()) {
            rawName = nameMatcher.group(1);
        }
        int lastSlash = Math.max(rawName.lastIndexOf('/'), rawName.lastIndexOf('\\'));
        String safeBase = (lastSlash >= 0 ? rawName.substring(lastSlash + 1) : rawName)
            .replaceAll("[^a-zA-Z0-9_$.-]", "_");
        if (!safeBase.endsWith(".class")) safeBase += ".class";

        byte[] classBytes;
        try {
            classBytes = Base64.getMimeDecoder().decode(b64Matcher.group(1));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, "{\"available\":false,\"error\":\"Invalid base64\"}");
            return;
        }

        Path tmpDir = Files.createTempDirectory("vf-");
        try {
            Path inDir = Files.createDirectory(tmpDir.resolve("in"));
            Path outDir = Files.createDirectory(tmpDir.resolve("out"));
            Path classFile = inDir.resolve(safeBase);
            Files.write(classFile, classBytes);

            String[] vfArgs = new String[] {
                "-log=ERROR",
                classFile.toString(),
                outDir.toString()
            };

            synchronized (DECOMPILE_LOCK) {
                vineflowerMain.invoke(null, (Object) vfArgs);
            }

            Path javaFile = null;
            try (Stream<Path> s = Files.list(outDir)) {
                javaFile = s.filter(f -> f.toString().endsWith(".java")).findFirst().orElse(null);
            }

            if (javaFile == null) {
                sendJson(exchange, 500, "{\"available\":true,\"error\":\"No Java output produced\"}");
                return;
            }

            String source = Files.readString(javaFile, StandardCharsets.UTF_8);
            sendJson(exchange, 200, "{\"available\":true,\"source\":" + jsonQuote(source) + "}");
        } catch (Throwable e) {
            Throwable cause = e.getCause() != null ? e.getCause() : e;
            sendJson(
                exchange,
                500,
                "{\"available\":true,\"error\":" + jsonQuote(String.valueOf(cause.getMessage())) + "}"
            );
        } finally {
            deleteRecursively(tmpDir);
        }
    }

    private static void deleteRecursively(Path dir) {
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static String jsonQuote(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
