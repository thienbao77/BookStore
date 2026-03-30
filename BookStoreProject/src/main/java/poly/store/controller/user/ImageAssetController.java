package poly.store.controller.user;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.beans.factory.annotation.Autowired;
import javax.servlet.ServletContext;

@Controller
public class ImageAssetController {

	@Autowired
	private ServletContext servletContext;

	@GetMapping("/assets/images/{folder}/{filename:.+}")
	public ResponseEntity<Resource> image(
			@PathVariable("folder") String folder,
			@PathVariable("filename") String filename) throws IOException {
		Path resolved = resolveExistingPath(folder, filename);
		if (resolved != null) {
			return buildImageResponse(resolved);
		}

		// Fallback mặc định để không trả 404 ảnh vỡ trên UI
		Path fallback = resolveExistingPath("imageProduct", "banner-1.jpg");
		if (fallback == null) {
			// Nếu không có cả ảnh fallback thì trả lỗi 404 thật để debug
			return ResponseEntity.notFound().build();
		}
		return buildImageResponse(fallback);
	}

	private Path resolveExistingPath(String folder, String filename) {
		// 1) Ưu tiên runtime real path của Spring (đúng thư mục đang serve)
		if (servletContext != null) {
			String realPath = servletContext.getRealPath("/assets/images/" + folder + "/" + filename);
			if (realPath != null) {
				Path p = Paths.get(realPath);
				if (Files.exists(p) && Files.isRegularFile(p)) {
					return p;
				}
			}
		}

		// 2) Fallback classpath (nếu đang chạy từ classpath/file)
		try {
			String classpathLocation = "static/assets/images/" + folder + "/" + filename;
			java.net.URL url = getClass().getClassLoader().getResource(classpathLocation);
			if (url != null && "file".equalsIgnoreCase(url.getProtocol())) {
				Path p = Paths.get(url.toURI());
				if (Files.exists(p) && Files.isRegularFile(p)) {
					return p;
				}
			}
		} catch (Exception ignored) {
			// Chỉ fallback tiếp nếu resolve không thành công
		}
		return null;
	}

	private ResponseEntity<Resource> buildImageResponse(Path path) throws MalformedURLException {
		File file = path.toFile();
		Resource resource = new UrlResource(file.toURI().toString());
		MediaType mediaType = MediaType.IMAGE_JPEG;
		String name = file.getName().toLowerCase();
		if (name.endsWith(".png")) {
			mediaType = MediaType.IMAGE_PNG;
		} else if (name.endsWith(".gif")) {
			mediaType = MediaType.IMAGE_GIF;
		} else if (name.endsWith(".webp")) {
			mediaType = MediaType.parseMediaType("image/webp");
		}
		return ResponseEntity.ok().contentType(mediaType).body(resource);
	}
}
