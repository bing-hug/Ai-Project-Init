package com.annualmeeting.service.poster;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.annualmeeting.service.settings.SettingsDoc;
import com.annualmeeting.service.settings.SettingsService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class HttpAiImageClientTest {

    @Test
    void allInputImagesAreSentAsBase64DataUrls() {
        byte[] source = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        byte[] outfit = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] background = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00
        };

        List<String> images = HttpAiImageClient.dataUrls(source, List.of(outfit, background));

        assertEquals(3, images.size());
        assertTrue(images.get(0).startsWith("data:image/jpeg;base64,"));
        assertTrue(images.get(1).startsWith("data:image/png;base64,"));
        assertTrue(images.get(2).startsWith("data:image/png;base64,"));
        assertFalse(images.stream().anyMatch(value -> value.contains("http")));
        assertArrayEquals(source, decode(images.get(0)));
        assertArrayEquals(outfit, decode(images.get(1)));
        assertArrayEquals(background, decode(images.get(2)));
    }

    @Test
    void openAiCompatibleRequestSendsThreeBase64ImagesInJson() throws Exception {
        byte[] resultImage = Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9Wl7S0sAAAAASUVORK5CYII=");
        AtomicReference<String> requestBody = new AtomicReference<>();
        AtomicReference<String> contentType = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/images/edits", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8));
            contentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            String response = "{\"data\":[{\"b64_json\":\""
                    + Base64.getEncoder().encodeToString(resultImage) + "\"}]}";
            byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            SettingsService settings = mock(SettingsService.class);
            SettingsDoc doc = new SettingsDoc();
            doc.aiConfig.provider = "openai";
            doc.aiConfig.model = "gpt-image-1";
            doc.aiConfig.baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            when(settings.internal()).thenReturn(doc);
            when(settings.effectiveApiKey()).thenReturn("test-key");

            byte[] source = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
            byte[] outfit = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
            byte[] background = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0B};

            byte[] actual = new HttpAiImageClient(settings)
                    .stylize(source, List.of(outfit, background), "prompt");

            assertArrayEquals(resultImage, actual);
            assertTrue(contentType.get().startsWith("application/json"));
            JsonNode body = new ObjectMapper().readTree(requestBody.get());
            assertEquals("1024x1536", body.path("size").asText());
            JsonNode images = body.path("image");
            assertEquals(3, images.size());
            for (JsonNode image : images) {
                assertTrue(image.asText().startsWith("data:image/"));
                assertTrue(image.asText().contains(";base64,"));
                assertFalse(image.asText().contains("http"));
            }
        } finally {
            server.stop(0);
        }
    }

    @Test
    void outputSizeFollowsSourceOrientation() throws Exception {
        assertEquals("2560x1440", HttpAiImageClient.seedreamSize(jpeg(1600, 900)));
        assertEquals("2304x1728", HttpAiImageClient.seedreamSize(jpeg(1200, 900)));
        assertEquals("2048x2048", HttpAiImageClient.seedreamSize(jpeg(1000, 1000)));
        assertEquals("1728x2304", HttpAiImageClient.seedreamSize(jpeg(900, 1200)));
        assertEquals("1440x2560", HttpAiImageClient.seedreamSize(jpeg(900, 1600)));

        assertEquals("1536x1024", HttpAiImageClient.openAiSize(jpeg(1600, 900)));
        assertEquals("1024x1024", HttpAiImageClient.openAiSize(jpeg(1000, 1000)));
        assertEquals("1024x1536", HttpAiImageClient.openAiSize(jpeg(900, 1200)));
    }

    private static byte[] jpeg(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", output);
        return output.toByteArray();
    }

    private static byte[] decode(String dataUrl) {
        return Base64.getDecoder().decode(dataUrl.substring(dataUrl.indexOf(',') + 1));
    }
}
