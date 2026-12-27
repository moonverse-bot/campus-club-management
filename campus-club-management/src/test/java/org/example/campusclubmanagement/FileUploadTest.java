package org.example.campusclubmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 图片上传与静态访问测试（上传目录指向 target/test-uploads，避免污染项目）
 */
@TestPropertySource(properties = "app.upload.dir=target/test-uploads")
class FileUploadTest extends AbstractIntegrationTest {

    private static final Path UPLOAD_ROOT = Paths.get("target/test-uploads").toAbsolutePath().normalize();

    private byte[] pngBytes() throws Exception {
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private MvcResult upload(String token, MockMultipartFile file) throws Exception {
        MockMultipartHttpServletRequestBuilder builder = multipart("/files/upload").file(file);
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return mockMvc.perform(builder).andReturn();
    }

    @Test
    void uploadValidPngReturnsUrl() throws Exception {
        createUser("t_file_uploader");
        String token = login("t_file_uploader");
        byte[] png = pngBytes();

        JsonNode resp = body(upload(token,
                new MockMultipartFile("file", "测试图片.png", "image/png", png)));
        assertThat(code(resp)).as(message(resp)).isEqualTo(200);

        JsonNode data = resp.path("data");
        String url = data.path("url").asText();
        assertThat(url).startsWith("/api/uploads/").endsWith(".png");
        // 存储文件名必须为 UUID，不能使用原始文件名
        String storedName = url.substring(url.lastIndexOf('/') + 1);
        assertThat(storedName).matches("[0-9a-f]{32}\\.png");
        assertThat(data.path("originalName").asText()).isEqualTo("测试图片.png");
        assertThat(data.path("size").asLong()).isEqualTo(png.length);
        assertThat(data.path("contentType").asText()).isEqualTo("image/png");

        Path stored = UPLOAD_ROOT.resolve(url.substring("/api/uploads/".length()));
        assertThat(Files.exists(stored)).isTrue();
        assertThat(Files.readAllBytes(stored)).isEqualTo(png);
    }

    @Test
    void invalidFilesAreRejected() throws Exception {
        createUser("t_file_invalid");
        String token = login("t_file_invalid");
        byte[] png = pngBytes();

        JsonNode textFile = body(upload(token,
                new MockMultipartFile("file", "evil.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8))));
        assertThat(code(textFile)).isEqualTo(500);
        assertThat(message(textFile)).contains("仅支持");

        JsonNode svgFile = body(upload(token,
                new MockMultipartFile("file", "evil.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8))));
        assertThat(code(svgFile)).isEqualTo(500);
        assertThat(message(svgFile)).contains("仅支持");

        JsonNode fakeImage = body(upload(token,
                new MockMultipartFile("file", "fake.png", "image/png", "not an image".getBytes(StandardCharsets.UTF_8))));
        assertThat(code(fakeImage)).isEqualTo(500);
        assertThat(message(fakeImage)).contains("不是有效的图片");

        JsonNode mismatch = body(upload(token,
                new MockMultipartFile("file", "mismatch.png", "image/jpeg", png)));
        assertThat(code(mismatch)).isEqualTo(500);
        assertThat(message(mismatch)).contains("文件类型与扩展名不匹配");
    }

    @Test
    void uploadWithoutLoginReturns401() throws Exception {
        mockMvc.perform(multipart("/files/upload")
                        .file(new MockMultipartFile("file", "a.png", "image/png", pngBytes())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadedFileIsAccessibleViaStaticUrl() throws Exception {
        createUser("t_file_viewer");
        String token = login("t_file_viewer");
        byte[] png = pngBytes();

        JsonNode resp = body(upload(token,
                new MockMultipartFile("file", "view.png", "image/png", png)));
        assertThat(code(resp)).isEqualTo(200);
        String url = resp.path("data").path("url").asText();
        // MockMvc 不支持 context-path，去掉 /api 前缀后请求静态资源
        String path = url.substring("/api".length());

        MvcResult result = mockMvc.perform(get(path)).andExpect(status().isOk()).andReturn();
        assertThat(result.getResponse().getContentType()).contains("image/png");
        assertThat(result.getResponse().getContentAsByteArray()).isEqualTo(png);
    }
}
