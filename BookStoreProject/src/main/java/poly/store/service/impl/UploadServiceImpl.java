package poly.store.service.impl;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URL;
import java.util.Locale;
import java.util.UUID;

import javax.servlet.ServletContext;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import poly.store.service.UploadService;

@Service
public class UploadServiceImpl implements UploadService {
	@Autowired
	ServletContext app;
	
	@Override
	public File save(MultipartFile file, String folder) {
		// Lưu vào classpath runtime "static" để đảm bảo URL /assets/images/... truy cập được.
		File dir;
		try {
			URL staticUrl = this.getClass().getClassLoader().getResource("static");
			if (staticUrl != null) {
				File staticDir = new File(staticUrl.toURI());
				dir = new File(staticDir, "assets/images/" + folder);
			} else {
				// Fallback khi không resolve được classpath static.
				String runtimePath = app.getRealPath("/assets/images/" + folder);
				dir = runtimePath != null
						? new File(runtimePath)
						: new File("target/classes/static/assets/images/" + folder);
			}
		} catch (Exception e) {
			String runtimePath = app.getRealPath("/assets/images/" + folder);
			dir = runtimePath != null
					? new File(runtimePath)
					: new File("target/classes/static/assets/images/" + folder);
		}

		if (!dir.exists()) {
			dir.mkdirs();
		}
		String originalName = file.getOriginalFilename();
		if (originalName == null || originalName.trim().isEmpty()) {
			// Tránh lưu file với tên null/empty dẫn tới không load được sau này
			throw new RuntimeException("Invalid upload filename");
		}

		// Sanitize filename để tránh lỗi 404 do ký tự đặc biệt/encode từ tên gốc.
		String ext = "";
		int dotIndex = originalName.lastIndexOf('.');
		if (dotIndex >= 0 && dotIndex < originalName.length() - 1) {
			ext = originalName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
		}

		// Chặn các loại không hỗ trợ (bạn có thể bổ sung thêm nếu cần).
		switch (ext) {
		case "jpg":
		case "jpeg":
		case "png":
		case "webp":
		case "gif":
			break;
		default:
			throw new RuntimeException("Unsupported image extension: " + ext);
		}

		String safeName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
		try {
			File savedFile = new File(dir, safeName);
			try (BufferedOutputStream stream = new BufferedOutputStream(new FileOutputStream(savedFile))) {
				stream.write(file.getBytes());
			}
			return savedFile;
		}catch(Exception e) {
			throw new RuntimeException(e);
		}
	}

}
