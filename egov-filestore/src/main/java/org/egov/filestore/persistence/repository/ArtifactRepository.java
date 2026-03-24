package org.egov.filestore.persistence.repository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.egov.common.contract.request.RequestInfo;
import org.egov.filestore.domain.model.FileInfo;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.filestore.domain.model.Resource;
import org.egov.filestore.persistence.entity.Artifact;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;

@Service
public class ArtifactRepository {

    private final FileStoreJpaRepository fileStoreJpaRepository;

    @Value("${filestore.base.path}")
    private String basePath;

    @Autowired
    public ArtifactRepository(FileStoreJpaRepository fileStoreJpaRepository) {
        this.fileStoreJpaRepository = fileStoreJpaRepository;
    }

    // ✅ SAVE FILE LOCALLY
    public List<String> save(List<org.egov.filestore.domain.model.Artifact> artifacts,
                             RequestInfo requestInfo) {

        List<Artifact> artifactEntities = new ArrayList<>();

        for (org.egov.filestore.domain.model.Artifact artifact : artifacts) {

            try {
                File file = new File(basePath,
                        artifact.getFileLocation().getFileName());

                file.getParentFile().mkdirs();

                Files.write(file.toPath(),
                        artifact.getMultipartFile().getBytes());

            } catch (Exception e) {
                throw new RuntimeException("Failed to store file locally", e);
            }

            artifactEntities.add(mapToEntity(artifact, requestInfo));
        }

        return fileStoreJpaRepository.saveAll(artifactEntities)
                .stream()
                .map(Artifact::getFileStoreId)
                .collect(Collectors.toList());
    }

    private Artifact mapToEntity(org.egov.filestore.domain.model.Artifact artifact,
                                 RequestInfo requestInfo) {

        FileLocation fileLocation = artifact.getFileLocation();

        return Artifact.builder()
                .fileStoreId(fileLocation.getFileStoreId())
                .fileName(fileLocation.getFileName())
                .contentType(artifact.getMultipartFile().getContentType())
                .module(fileLocation.getModule())
                .tag(fileLocation.getTag())
                .tenantId(fileLocation.getTenantId())
                .fileSource("LOCAL")
                .build();
    }

    // ✅ READ FILE FROM LOCAL
    public Resource find(String fileStoreId,
                         String tenantId) throws IOException {

        Artifact artifact =
                fileStoreJpaRepository.findByFileStoreIdAndTenantId(fileStoreId, tenantId);

        if (artifact == null)
            throw new CustomException("NOT_FOUND",
                    "Invalid filestoreid or tenantid");

        File file = new File(basePath, artifact.getFileName());

        if (!file.exists())
            throw new CustomException("FILE_NOT_FOUND",
                    "File not found on server");

        UrlResource resource = new UrlResource(file.toURI());

        return new Resource(
                artifact.getContentType(),
                artifact.getFileName(),
                resource,
                artifact.getTenantId(),
                file.length() + " bytes"
        );
    }

    public List<FileInfo> findByTag(String tag, String tenantId) {

        return fileStoreJpaRepository.findByTagAndTenantId(tag, tenantId)
                .stream()
                .map(this::mapArtifactToFileInfo)
                .collect(Collectors.toList());
    }

    private FileInfo mapArtifactToFileInfo(Artifact artifact) {

        FileLocation fileLocation =
                new FileLocation(
                        artifact.getFileStoreId(),
                        artifact.getModule(),
                        artifact.getTag(),
                        artifact.getTenantId(),
                        artifact.getFileName(),
                        artifact.getFileSource()
                );

        return new FileInfo(
                artifact.getContentType(),
                fileLocation,
                artifact.getTenantId()
        );
    }

    public List<Artifact> getByTenantIdAndFileStoreIdList(String tenantId,
                                                          List<String> fileStoreIds) {

        return fileStoreJpaRepository
                .findByTenantIdAndFileStoreIdList(tenantId, fileStoreIds);
    }
}
