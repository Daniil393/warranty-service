package com.warranty.document_service.storage;

import com.warranty.contracts.service.BusinessException;
import com.warranty.contracts.service.NotFoundException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Component
public class DocumentStorage {
    private final Path uploadDirectory;

    public DocumentStorage(@Value("${app.upload-dir:./uploads}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    @PostConstruct
    void initialize() throws IOException {
        Files.createDirectories(uploadDirectory);
    }

    public String store(InputStream input, String extension) throws IOException {
        String storedName = UUID.randomUUID() + extension;
        Files.copy(input, resolve(storedName), StandardCopyOption.REPLACE_EXISTING);
        return storedName;
    }

    public Resource load(String storedName) {
        try {
            Resource resource = new UrlResource(resolve(storedName).toUri());
            if (!resource.exists() || !resource.isReadable()) throw new NotFoundException("Файл отсутствует в хранилище");
            return resource;
        } catch (MalformedURLException exception) {
            throw new BusinessException("Не удалось прочитать файл", exception);
        }
    }

    public void delete(String storedName) throws IOException {
        Files.deleteIfExists(resolve(storedName));
    }

    private Path resolve(String storedName) {
        Path path = uploadDirectory.resolve(storedName).normalize();
        if (!path.startsWith(uploadDirectory)) throw new BusinessException("Некорректный путь к файлу");
        return path;
    }
}
