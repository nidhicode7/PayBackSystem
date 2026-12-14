package in.dicepay.reimbursement.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.*;

@DisplayName("MediaTypeUtils Tests")
class MediaTypeUtilsTest {

    @ParameterizedTest(name = "File ''{0}'' → {1}")
    @CsvSource({
            "photo.jpg,       image/jpeg",
            "photo.jpeg,      image/jpeg",
            "image.png,       image/png",
            "animated.gif,    image/gif",
            "photo.webp,      image/webp",
            "document.pdf,    application/pdf"
    })
    @DisplayName("Resolve known media types")
    void testResolveMediaType_Known(String fileName, String expectedMediaType) {
        MediaType result = MediaTypeUtils.resolveMediaType(fileName);
        assertThat(result.toString()).isEqualTo(expectedMediaType);
    }

    @Test @DisplayName("Unknown extension returns application/octet-stream")
    void testResolveMediaType_Unknown() {
        MediaType result = MediaTypeUtils.resolveMediaType("file.xyz");
        assertThat(result).isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @Test @DisplayName("Case insensitive extension matching")
    void testResolveMediaType_CaseInsensitive() {
        assertThat(MediaTypeUtils.resolveMediaType("PHOTO.JPG")).isEqualTo(MediaType.IMAGE_JPEG);
        assertThat(MediaTypeUtils.resolveMediaType("IMAGE.PNG")).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(MediaTypeUtils.resolveMediaType("Doc.PDF")).isEqualTo(MediaType.APPLICATION_PDF);
    }

    @Test @DisplayName("File with path resolves correctly")
    void testResolveMediaType_WithPath() {
        assertThat(MediaTypeUtils.resolveMediaType("/uploads/receipts/photo.jpg"))
                .isEqualTo(MediaType.IMAGE_JPEG);
    }

    @Test @DisplayName("File with no extension returns octet-stream")
    void testResolveMediaType_NoExtension() {
        assertThat(MediaTypeUtils.resolveMediaType("README"))
                .isEqualTo(MediaType.APPLICATION_OCTET_STREAM);
    }

    @Test @DisplayName("File with dots in name resolves by last extension")
    void testResolveMediaType_DotsInName() {
        assertThat(MediaTypeUtils.resolveMediaType("my.file.name.png"))
                .isEqualTo(MediaType.IMAGE_PNG);
    }
}
