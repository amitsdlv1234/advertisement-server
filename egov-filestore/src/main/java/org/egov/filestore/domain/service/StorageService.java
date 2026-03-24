package org.egov.filestore.domain.service;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.RandomStringUtils;
import org.egov.common.contract.request.RequestInfo;
import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.domain.model.Artifact;
import org.egov.filestore.domain.model.FileInfo;
import org.egov.filestore.domain.model.FileLocation;
import org.egov.filestore.domain.model.Resource;
import org.egov.filestore.persistence.repository.ArtifactRepository;
import org.egov.filestore.repository.impl.CloudFileMgrUtils;
import org.egov.filestore.validator.StorageValidator;
import org.egov.tracer.model.CustomException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class StorageService {

    @Autowired
    private CloudFileMgrUtils util;

    private final ArtifactRepository artifactRepository;
    private final IdGeneratorService idGeneratorService;
    private final FileStoreConfig fileStoreConfig;
    private final StorageValidator storageValidator;
    private final FileStoreConfig configs;

    private static final String UPLOAD_MESSAGE =
            "Received upload request for jurisdiction: %s, module: %s, tag: %s with file count: %s";

    @Value("${filename.length}")
    private Integer filenameLength;

    @Value("${filename.useletters}")
    private Boolean useLetters;

    @Value("${filename.usenumbers}")
    private Boolean useNumbers;

    @Autowired
    public StorageService(
            ArtifactRepository artifactRepository,
            IdGeneratorService idGeneratorService,
            FileStoreConfig fileStoreConfig,
            StorageValidator storageValidator,
            FileStoreConfig configs) {

        this.artifactRepository = artifactRepository;
        this.idGeneratorService = idGeneratorService;
        this.fileStoreConfig = fileStoreConfig;
        this.storageValidator = storageValidator;
        this.configs = configs;
    }

    public List<String> save(List<MultipartFile> filesToStore,
                             String module,
                             String tag,
                             String tenantId,
                             RequestInfo requestInfo) {

        log.info(String.format(UPLOAD_MESSAGE, tenantId, module, tag, filesToStore.size()));

        List<Artifact> artifacts = mapFilesToArtifact(filesToStore, module, tag, tenantId);
        return this.artifactRepository.save(artifacts, requestInfo);
    }

    private List<Artifact> mapFilesToArtifact(List<MultipartFile> files,
                                              String module,
                                              String tag,
                                              String tenantId) {

        final String folderName = getFolderName(module, tenantId);
        List<Artifact> artifacts = new ArrayList<>();

        for (MultipartFile file : files) {

            String randomString = RandomStringUtils.random(filenameLength, useLetters, useNumbers);
            String originalFileName = file.getOriginalFilename();
            String extension = FilenameUtils.getExtension(originalFileName);

            String fileName = folderName + System.currentTimeMillis() + randomString + "." + extension;

            String id = this.idGeneratorService.getId();
            FileLocation fileLocation = new FileLocation(id, module, tag, tenantId, fileName, null);

            try {
                String inputStreamAsString =
                        IOUtils.toString(file.getInputStream(), fileStoreConfig.getImageCharsetType());

                Artifact artifact = Artifact.builder()
                        .fileContentInString(inputStreamAsString)
                        .multipartFile(file)
                        .fileLocation(fileLocation)
                        .build();

                storageValidator.validate(artifact);

                if (fileStoreConfig.getImageFormats()
                        .contains(FilenameUtils.getExtension(originalFileName))) {
                    setThumbnailImages(artifact);
                }

                artifacts.add(artifact);

            } catch (IOException e) {
                log.error("IO Exception while mapping files to artifact: {}", e.getMessage());
                throw new CustomException("FILE_PROCESSING_ERROR",
                        "Failed while processing uploaded file");
            }
        }

        return artifacts;
    }

    private void setThumbnailImages(Artifact artifact) {

        String completeName = artifact.getFileLocation().getFileName();
        int index = completeName.indexOf('/');
        String fileNameWithPath = completeName.substring(index + 1);

        try {

            String imagetype =
                    FilenameUtils.getExtension(artifact.getMultipartFile().getOriginalFilename());

            if (fileStoreConfig.getImageFormats().contains(imagetype)) {

                InputStream ipStreamForImg = IOUtils.toInputStream(
                        artifact.getFileContentInString(),
                        configs.getImageCharsetType());

                Map<String, BufferedImage> mapOfImagesAndPaths =
                        util.createVersionsOfImage(ipStreamForImg, fileNameWithPath);

                artifact.setThumbnailImages(mapOfImagesAndPaths);
            }

        } catch (IOException e) {
            log.error("EG_FILESTORE_INPUT_ERROR", e);
            throw new CustomException("EG_FILESTORE_INPUT_ERROR",
                    "Failed to read input stream from multipart file");
        }
    }

    // 🔥 FIXED: removed bucket logic completely
    private String getFolderName(String module, String tenantId) {

        Calendar calendar = Calendar.getInstance();
        return getFolderName(module, tenantId, calendar);
    }

    public Resource retrieve(String fileStoreId, String tenantId) throws IOException {
        return artifactRepository.find(fileStoreId, tenantId);
    }

    public List<FileInfo> retrieveByTag(String tag, String tenantId) {
        return artifactRepository.findByTag(tag, tenantId);
    }

    public Map<String, String> getUrls(String tenantId, List<String> fileStoreIds) {

        List<org.egov.filestore.persistence.entity.Artifact> artifacts =
                artifactRepository.getByTenantIdAndFileStoreIdList(tenantId, fileStoreIds);

        return artifacts.stream().collect(Collectors.toMap(
                a -> a.getFileStoreId(),
                a -> "/filestore/v1/files/id?fileStoreId="
                        + a.getFileStoreId()
                        + "&tenantId="
                        + a.getTenantId()
        ));
    }

    private String getFolderName(String module,
                                 String tenantId,
                                 Calendar calendar) {

        return tenantId + "/" +
                module + "/" +
                calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.ENGLISH) + "/" +
                calendar.get(Calendar.DATE) + "/";
    }
}
