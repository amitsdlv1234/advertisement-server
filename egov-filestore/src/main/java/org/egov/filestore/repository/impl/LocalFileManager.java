package org.egov.filestore.repository.impl;

import org.egov.filestore.repository.FileManager;
import org.egov.filestore.persistence.entity.Artifact;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.UrlResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@ConditionalOnProperty(name = "filestore.storage.type", havingValue = "LOCAL")
public class LocalFileManager implements FileManager {

    @Value("${filestore.base.path}")
    private String basePath;

    @Override
    public void save(String path, byte[] content) throws IOException {
        File file = new File(basePath, path);
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), content);
    }

    @Override
    public Resource retrieve(String path) throws IOException {
        File file = new File(basePath, path);
        return new UrlResource(file.toURI());
    }

    @Override
    public Map<String, String> getUrls(List<Artifact> artifacts) {
        return artifacts.stream()
                .collect(Collectors.toMap(
                        a -> a.getFileStoreId(),
                        a -> "/filestore/v1/files/id?fileStoreId=" +
                                a.getFileStoreId() +
                                "&tenantId=" + a.getTenantId()
                ));
    }
}
