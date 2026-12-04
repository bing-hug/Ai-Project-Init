package com.aiproject.init.service.poster;

import com.aiproject.init.service.settings.SettingsDoc;
import com.aiproject.init.service.settings.SettingsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 真实图片供应商调用。
 * volcengine（字节火山方舟 Seedream）走 JSON 的 images/generations；
 * openai 兼容接口继续走 multipart 的 images/edits。
 */
@Component
public class HttpAiImageClient implements AiImageClient {

    private static final String VOLCENGINE_BASE = "https://ark.cn-beijing.volces.com/api/v3";
    private static final String VOLCENGINE_MODEL = "doubao-seedream-4-0-250828";
    /** 3:4 竖版，满足 Seedream 4.x / 5.x 的总像素与宽高比限制。 */
    private static final String POSTER_SIZE = "1728x2304";

    private final SettingsService settings;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    public HttpAiImageClient(SettingsService settings) {
        this.settings = settings;
    }

    @Override
    public String name() {
        return "http";
    }

    @Override
    public byte[] stylize(byte[] source, String styleKey, String prompt) {
        SettingsDoc.AiConfig config = settings.internal().aiConfig;
        String text = prompt == null || prompt.isBlank() ? styleKey : prompt;
        if (isVolcengine(config.provider)) {
            return stylizeByVolcengine(config, source, text);
        }
        return stylizeByOpenAi(config, source, styleKey, text);
    }

    public static boolean isVolcengine(String provider) {
        if (provider == null) {
            return false;
        }
        String value = provider.trim().toLowerCase();
        return "volcengine".equals(value) || "bytedance".equals(value)
                || "doubao".equals(value) || "ark".equals(value);
    }

    private byte[] stylizeByVolcengine(SettingsDoc.AiConfig config, byte[] source, String prompt) {
        String baseUrl = config.baseUrl == null || config.baseUrl.isBlank()
                ? VOLCENGINE_BASE : config.baseUrl.replaceAll("/+$", "");
        String model = config.model == null || config.model.isBlank() ? VOLCENGINE_MODEL : config.model;
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("prompt", prompt);
            body.put("image", "data:" + mimeOf(source) + ";base64,"
                    + Base64.getEncoder().encodeToString(source));
            body.put("size", POSTER_SIZE);
            body.put("response_format", "b64_json");
            body.put("watermark", false);

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/images/generations"))
                    .timeout(Duration.ofSeconds(170))
                    .header("Authorization", "Bearer " + settings.effectiveApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            JsonNode root = null;
            try {
                root = mapper.readTree(response.body());
            } catch (Exception ignored) {
                // 非 JSON 错误页按状态码提示
            }
            if (response.statusCode() >= 300) {
                String message = root == null ? "" : root.path("error").path("message").asText("");
                throw new AiImageException(message.isBlank()
                        ? "字节方舟返回 " + response.statusCode() + "，请检查模型与密钥"
                        : "字节方舟：" + trim(message));
            }
            if (root == null) {
                throw new AiImageException("字节方舟返回内容无法解析，请重试");
            }
            JsonNode data = root.path("data");
            if (data.isArray() && !data.isEmpty()) {
                JsonNode first = data.get(0);
                String itemError = first.path("error").path("message").asText("");
                if (!itemError.isBlank()) {
                    throw new AiImageException("字节方舟：" + trim(itemError));
                }
                String b64 = first.path("b64_json").asText("");
                if (!b64.isBlank()) {
                    return Base64.getDecoder().decode(b64);
                }
                String imageUrl = first.path("url").asText("");
                if (!imageUrl.isBlank()) {
                    return download(imageUrl);
                }
            }
            throw new AiImageException("字节方舟未返回图片，请重试");
        } catch (AiImageException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiImageException("字节方舟连接失败，请检查网络与接口地址", ex);
        }
    }

    private byte[] stylizeByOpenAi(SettingsDoc.AiConfig config, byte[] source, String styleKey,
            String prompt) {
        String baseUrl = config.baseUrl == null || config.baseUrl.isBlank()
                ? "https://api.openai.com/v1" : config.baseUrl.replaceAll("/+$", "");
        try {
            String boundary = "----xuanke" + System.currentTimeMillis();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeField(body, boundary, "model", config.model);
            writeField(body, boundary, "prompt", prompt == null ? styleKey : prompt);
            writeField(body, boundary, "size", "1024x1536");
            body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            body.write("Content-Disposition: form-data; name=\"image\"; filename=\"source.jpg\"\r\n"
                    .getBytes(StandardCharsets.UTF_8));
            body.write("Content-Type: image/jpeg\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            body.write(source);
            body.write("\r\n".getBytes(StandardCharsets.UTF_8));
            body.write(("--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/images/edits"))
                    .timeout(Duration.ofSeconds(170))
                    .header("Authorization", "Bearer " + settings.effectiveApiKey())
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new AiImageException("AI 服务返回 " + response.statusCode() + "，请重试");
            }
            String json = response.body();
            int start = json.indexOf("\"b64_json\":\"");
            if (start >= 0) {
                int from = start + 11;
                int end = json.indexOf('"', from);
                return Base64.getDecoder().decode(json.substring(from, end));
            }
            throw new AiImageException("AI 服务未返回图片，请重试");
        } catch (AiImageException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiImageException("AI 服务连接失败，请重试", ex);
        }
    }

    private byte[] download(String imageUrl) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(imageUrl))
                .timeout(Duration.ofSeconds(60))
                .GET()
                .build();
        HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() >= 300 || response.body() == null || response.body().length == 0) {
            throw new AiImageException("字节方舟返回的图片下载失败，请重试");
        }
        return response.body();
    }

    private static String mimeOf(byte[] data) {
        if (data.length > 4 && (data[0] & 0xFF) == 0x89 && data[1] == 0x50) {
            return "image/png";
        }
        if (data.length > 12 && data[0] == 'R' && data[1] == 'I' && data[8] == 'W') {
            return "image/webp";
        }
        return "image/jpeg";
    }

    private static String trim(String message) {
        String value = message.replaceAll("\\s+", " ").trim();
        return value.length() > 200 ? value.substring(0, 200) + "…" : value;
    }

    private void writeField(ByteArrayOutputStream body, String boundary, String name, String value)
            throws Exception {
        if (value == null) {
            return;
        }
        body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(("Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8));
        body.write(value.getBytes(StandardCharsets.UTF_8));
        body.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }
}
