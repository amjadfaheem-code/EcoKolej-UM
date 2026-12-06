import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

public class AIHelper {
    private static final String CONFIG_FILE = "config.txt";
    private static final String LOG_FILE = "ai_log.txt";
    private static final String ILMU_ENDPOINT = "https://api.ilmu.ai/v1/chat/completions";
    private static final String ILMU_MODEL = "ilmu-mini-v3.3";

    // Step 1: Read API_KEY from config.txt
    private static String loadApiKey() throws AIServiceException {
        File file = new File(CONFIG_FILE);
        if (!file.exists()) {
            throw new AIServiceException("config.txt not found. Running in offline mode.");
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("API_KEY=")) {
                    String key = line.substring("API_KEY=".length()).trim();
                    if (key.isEmpty() || key.equals("YOUR_API_KEY_HERE")) {
                        throw new AIServiceException("API key is not configured in config.txt.");
                    }
                    return key;
                }
            }
        } catch (IOException e) {
            throw new AIServiceException("Failed to read config.txt: " + e.getMessage(), e);
        }

        throw new AIServiceException("API_KEY entry missing in config.txt.");
    }

    // Step 2: Send prompt to ILMU API using HttpURLConnection
    public static String ask(String prompt) throws AIServiceException {
        if (prompt == null || prompt.trim().isEmpty()) {
            throw new AIServiceException("Prompt cannot be empty.");
        }

        String apiKey = loadApiKey();
        String systemPrompt = "You are EcoAI, a helpful campus sustainability assistant for Universiti Malaya residential colleges. "
                + "Keep answers practical, encouraging, and concise (under 120 words). User question: " + prompt;

        HttpURLConnection conn = null;
        try {
            URL url = new URL(ILMU_ENDPOINT);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(12000);
            conn.setDoOutput(true);

            String safePrompt = escapeJson(systemPrompt);
            String jsonBody = "{\"model\":\"" + ILMU_MODEL + "\",\"messages\":[{\"role\":\"user\",\"content\":\"" + safePrompt + "\"}]}";

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int status = conn.getResponseCode();
            InputStream stream = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();

            StringBuilder responseBuilder = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String responseLine;
                while ((responseLine = br.readLine()) != null) {
                    responseBuilder.append(responseLine.trim());
                }
            }

            String rawJson = responseBuilder.toString();
            if (status < 200 || status >= 300) {
                throw new AIServiceException("ILMU API HTTP " + status + " error: " + rawJson);
            }

            String extractedReply = extractTextFromJson(rawJson);
            logInteraction(prompt, extractedReply);
            return extractedReply;

        } catch (IOException e) {
            throw new AIServiceException("Network error contacting ILMU service: " + e.getMessage(), e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    // Step 3: Manual JSON parsing via indexOf and substring (no external JSON libraries)
    private static String extractTextFromJson(String json) throws AIServiceException {
        String marker = "\"content\":";
        int markerIndex = json.indexOf(marker);
        if (markerIndex == -1) {
            throw new AIServiceException("Could not find 'content' field in AI JSON response.");
        }

        int startQuote = json.indexOf("\"", markerIndex + marker.length());
        if (startQuote == -1) {
            throw new AIServiceException("Malformed JSON string in AI response.");
        }

        int endQuote = -1;
        for (int i = startQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\') {
                i++; // Skip escaped characters like \" or \n
            } else if (c == '"') {
                endQuote = i;
                break;
            }
        }

        if (endQuote == -1) {
            throw new AIServiceException("Unterminated string in AI JSON response.");
        }

        String rawText = json.substring(startQuote + 1, endQuote);
        return unescapeJson(rawText);
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static String unescapeJson(String text) {
        return text.replace("\\n", "\n")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    // Step 4: Append timestamped prompt & reply to ai_log.txt
    private static void logInteraction(String prompt, String reply) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LOG_FILE, true))) {
            writer.write("[" + LocalDateTime.now() + "]");
            writer.newLine();
            writer.write("PROMPT: " + prompt);
            writer.newLine();
            writer.write("REPLY : " + reply);
            writer.newLine();
            writer.write("------------------------------------------");
            writer.newLine();
        } catch (IOException e) {
            System.out.println("[AIHelper Warning] Could not write to ai_log.txt: " + e.getMessage());
        }
    }

    // Step 5: Offline fallback when AIServiceException is caught
    public static String getOfflineFallback(String prompt) {
        String p = (prompt == null) ? "" : prompt.toLowerCase();
        if (p.contains("plastic") || p.contains("bottle") || p.contains("tumbler")) {
            return "[Offline EcoTip] Bring a reusable tumbler to the kolej cafe to cut single-use plastic and earn +15 EcoPoints!";
        } else if (p.contains("food") || p.contains("surplus") || p.contains("nasi")) {
            return "[Offline EcoTip] Post extra packed meals under Surplus Items before 8 PM so fellow residents can claim them zero-waste.";
        } else if (p.contains("electric") || p.contains("fan") || p.contains("aircond")) {
            return "[Offline EcoTip] Switch off dorm fans and unplug chargers when heading to FSKTM lectures to save energy.";
        }
        return "[Offline EcoTip] Small daily habits add up! Log a zero-waste or transport habit today, or share unused dorm items with your block.";
    }
}