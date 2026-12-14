package in.dicepay.reimbursement.util;

import java.util.Map;

import org.springframework.http.MediaType;

/**
 * Thread-safe utility for resolving MIME types from file extensions.
 *
 * <p>Covers the common receipt/attachment formats (JPEG, PNG, GIF, WebP, PDF).
 * Falls back to {@code application/octet-stream} for unknown extensions.</p>
 *
 * <h3>Usage</h3>
 * <pre>{@code
 *   MediaType type = MediaTypeUtils.resolveMediaType("invoice.pdf");
 *   // → application/pdf
 * }</pre>
 */
public final class MediaTypeUtils {

    /** Maps common file extensions to MIME types. */
    private static final Map<String, MediaType> EXTENSION_MEDIA_TYPES = Map.of(
            ".jpg", MediaType.IMAGE_JPEG,
            ".jpeg", MediaType.IMAGE_JPEG,
            ".png", MediaType.IMAGE_PNG,
            ".gif", MediaType.IMAGE_GIF,
            ".webp", MediaType.parseMediaType("image/webp"),
            ".pdf", MediaType.APPLICATION_PDF
    );

    private MediaTypeUtils() {
        // utility class — no instances
    }

    /**
     * Determines the {@link MediaType} from the file extension.
     * Falls back to {@code application/octet-stream} for unknown extensions.
     *
     * @param fileName the file name (e.g. {@code "receipt.jpg"})
     * @return the resolved media type
     */
    public static MediaType resolveMediaType(String fileName) {
        String lower = fileName.toLowerCase();
        return EXTENSION_MEDIA_TYPES.entrySet().stream()
                .filter(e -> lower.endsWith(e.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
    }
}
