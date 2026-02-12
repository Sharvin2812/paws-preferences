package com.insighthub.commerce.service;

import com.insighthub.commerce.model.Dataset;
import com.insighthub.commerce.model.User;
import com.insighthub.commerce.repo.DatasetRepository;
import com.insighthub.commerce.repo.UserRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DatasetService {
    private final DatasetRepository datasetRepository;
    private final UserRepository userRepository;
    private final Path datasetRoot;

    public DatasetService(DatasetRepository datasetRepository,
                          UserRepository userRepository,
                          @Value("${app.storage.path}") String storagePath) {
        this.datasetRepository = datasetRepository;
        this.userRepository = userRepository;
        this.datasetRoot = Path.of(storagePath, "datasets");
    }

    public Dataset upload(Long userId, String name, MultipartFile file) {
        User user = userRepository.findById(userId).orElseThrow();
        try {
            Files.createDirectories(datasetRoot);
            String safeFile = UUID.randomUUID() + "-" + file.getOriginalFilename();
            Path target = datasetRoot.resolve(safeFile);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            Dataset dataset = new Dataset();
            dataset.setUser(user);
            dataset.setName(name == null || name.isBlank() ? file.getOriginalFilename() : name);
            dataset.setFilePath(target.toString());
            return datasetRepository.save(dataset);
        } catch (IOException e) {
            throw new RuntimeException("Upload failed", e);
        }
    }
}
