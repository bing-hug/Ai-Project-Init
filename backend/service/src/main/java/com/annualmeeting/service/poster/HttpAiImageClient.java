package com.annualmeeting.service.poster;

import com.annualmeeting.service.settings.SettingsDoc;
import com.annualmeeting.service.settings.SettingsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.springframework.stereotype.Component;

/**
 * 真实图片供应商调用。
 * volcengine（字节火山方舟 Seedream）走 JSON 的 images/generations；
 * openai 兼容接口继续走 multipart 的 images/edits。
 */
@Component
public class HttpAiImageClient implements AiImageClient {

    private static final String VOLCENGINE_BASE = "https://ark.cn-beijing.volces.com/api/v3";
    private static final String VOLCENGINE_MODEL = "doubao-seedream-5-5-261028";
    private static final String DEFAULT_SEEDREAM_SIZE = "1728x2304";
    private static final String DEFAULT_OPENAI_SIZE = "1024x1536";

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
    public byte[] stylize(byte[] source, List<byte[]> references, String prompt) {
        SettingsDoc.AiConfig config = settings.internal().aiConfig;
        String text = prompt == null ? "" : prompt;
        List<byte[]> refs = references == null ? List.of() : references;
        if (isVolcengine(config.provider)) {
            return stylizeByVolcengine(config, source, refs, text);
        }
        return stylizeByOpenAi(config, source, refs, text);
    }

    public static boolean isVolcengine(String provider) {
        if (provider == null) {
            return false;
        }
        String value = provider.trim().toLowerCase();
        return "volcengine".equals(value) || "bytedance".equals(value)
                || "doubao".equals(value) || "ark".equals(value);
    }

    private byte[] stylizeByVolcengine(SettingsDoc.AiConfig config, byte[] source,
            List<byte[]> references, String prompt) {
        String baseUrl = config.baseUrl == null || config.baseUrl.isBlank()
                ? VOLCENGINE_BASE : config.baseUrl.replaceAll("/+$", "");
        String model = config.model == null || config.model.isBlank() ? VOLCENGINE_MODEL : config.model;
        try {
            List<String> images = dataUrls(source, references);
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", model);
            body.put("prompt", prompt);
            body.put("image", images);
            body.put("size", seedreamSize(source));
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

    private byte[] stylizeByOpenAi(SettingsDoc.AiConfig config, byte[] source,
            List<byte[]> references, String prompt) {
        String size = openAiSize(source);
        String baseUrl = config.baseUrl == null ? "" : config.baseUrl.toLowerCase();
        if (baseUrl.contains("api.openai.com")) {
            // 官方 images/edits 只接受 multipart 文件，不接受 base64 入参。
            return stylizeByOpenAiMultipart(config, source, references, prompt, size);
        }
        List<String> images = dataUrls(source, references);
        byte[] result = stylizeByOpenAiJson(config, images, prompt, size);
        if (result != null) {
            return result;
        }
        // 兼容网关若拒绝了 base64 JSON，再退回 multipart，保证两类接口都能出图。
        return stylizeByOpenAiMultipart(config, source, references, prompt, size);
    }

    /**
     * OpenAI 兼容网关的 base64 入参：三张图都转成 data URL，绝不把本站图片地址发给 AI。
     * 若网关不支持 JSON 图片（返回 400/404/415/422），返回 null 交给 multipart 兜底。
     */
    private byte[] stylizeByOpenAiJson(SettingsDoc.AiConfig config, List<String> images,
            String prompt, String size) {
        String baseUrl = config.baseUrl == null || config.baseUrl.isBlank()
                ? "https://api.openai.com/v1" : config.baseUrl.replaceAll("/+$", "");
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", config.model);
            body.put("prompt", prompt);
            body.put("image", images);
            body.put("size", size);
            body.put("response_format", "b64_json");

            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/images/edits"))
                    .timeout(Duration.ofSeconds(170))
                    .header("Authorization", "Bearer " + settings.effectiveApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            mapper.writeValueAsString(body), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 400 || response.statusCode() == 404
                    || response.statusCode() == 415 || response.statusCode() == 422) {
                return null;
            }
            if (response.statusCode() >= 300) {
                throw new AiImageException("AI 服务返回 " + response.statusCode() + "，请重试");
            }
            JsonNode root = mapper.readTree(response.body());
            JsonNode data = root.path("data");
            if (data.isArray() && !data.isEmpty()) {
                JsonNode first = data.get(0);
                String b64 = first.path("b64_json").asText("");
                if (!b64.isBlank()) {
                    return Base64.getDecoder().decode(b64);
                }
                String imageUrl = first.path("url").asText("");
                if (!imageUrl.isBlank()) {
                    return download(imageUrl);
                }
            }
            throw new AiImageException("AI 服务未返回图片，请重试");
        } catch (AiImageException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AiImageException("AI 服务连接失败，请重试", ex);
        }
    }

    private byte[] stylizeByOpenAiMultipart(SettingsDoc.AiConfig config, byte[] source,
            List<byte[]> references, String prompt, String size) {
        String baseUrl = config.baseUrl == null || config.baseUrl.isBlank()
                ? "https://api.openai.com/v1" : config.baseUrl.replaceAll("/+$", "");
        try {
            String boundary = "----annualMeeting" + System.currentTimeMillis();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeField(body, boundary, "model", config.model);
            writeField(body, boundary, "prompt", prompt);
            writeField(body, boundary, "size", size);
            String imageField = references.isEmpty() ? "image" : "image[]";
            writeFile(body, boundary, imageField, "source.jpg", source);
            for (int i = 0; i < references.size(); i++) {
                byte[] reference = references.get(i);
                String ext = mimeOf(reference).endsWith("png") ? "png" : "jpg";
                writeFile(body, boundary, "image[]", "reference-" + i + "." + ext, reference);
            }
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

    /**
     * 输出画幅跟随原图：多人横图不再强制改竖版，无法读取尺寸时沿用原 3:4 默认值。
     */
    static String seedreamSize(byte[] source) {
        double ratio = sourceAspectRatio(source);
        if (Double.isNaN(ratio)) {
            return DEFAULT_SEEDREAM_SIZE;
        }
        if (ratio >= 1.5) {
            return "2560x1440";
        }
        if (ratio > 1.05) {
            return "2304x1728";
        }
        if (ratio >= 0.95) {
            return "2048x2048";
        }
        if (ratio <= 0.65) {
            return "1440x2560";
        }
        return DEFAULT_SEEDREAM_SIZE;
    }

    static String openAiSize(byte[] source) {
        double ratio = sourceAspectRatio(source);
        if (Double.isNaN(ratio)) {
            return DEFAULT_OPENAI_SIZE;
        }
        if (ratio > 1.05) {
            return "1536x1024";
        }
        if (ratio >= 0.95) {
            return "1024x1024";
        }
        return DEFAULT_OPENAI_SIZE;
    }

    private static double sourceAspectRatio(byte[] source) {
        if (source == null || source.length == 0) {
            return Double.NaN;
        }
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(source));
            if (image == null || image.getHeight() == 0) {
                return Double.NaN;
            }
            return image.getWidth() / (double) image.getHeight();
        } catch (Exception ex) {
            return Double.NaN;
        }
    }

    /** 三张输入图统一转 base64 data URL：打卡照、服装、背景。 */
    static List<String> dataUrls(byte[] source, List<byte[]> references) {
        List<String> images = new ArrayList<>();
        images.add(dataUrl(source));
        if (references != null) {
            for (byte[] reference : references) {
                images.add(dataUrl(reference));
            }
        }
        return images;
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

    private static String dataUrl(byte[] data) {
        return "data:" + mimeOf(data) + ";base64," + Base64.getEncoder().encodeToString(data);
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

    private void writeFile(ByteArrayOutputStream body, String boundary, String name, String filename,
            byte[] data) throws Exception {
        body.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(("Content-Disposition: form-data; name=\"" + name + "\"; filename=\"" + filename
                + "\"\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(("Content-Type: " + mimeOf(data) + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        body.write(data);
        body.write("\r\n".getBytes(StandardCharsets.UTF_8));
    }
}
