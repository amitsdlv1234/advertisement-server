package org.egov.filestore.domain.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.filestore.config.FileStoreConfig;
import org.egov.filestore.domain.model.FileInfo;
import org.egov.filestore.domain.model.Resource;
import org.egov.filestore.persistence.repository.ArtifactRepository;
import org.egov.filestore.persistence.repository.FileStoreJpaRepository;
import org.egov.filestore.validator.StorageValidator;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StorageServiceTest {

    private StorageService buildService(ArtifactRepository artifactRepository) {
        IdGeneratorService idGeneratorService = new IdGeneratorService();
        FileStoreConfig fileStoreConfig = new FileStoreConfig();
        StorageValidator storageValidator = new StorageValidator(new FileStoreConfig());
        FileStoreConfig configs = new FileStoreConfig();

        return new StorageService(
                artifactRepository,
                idGeneratorService,
                fileStoreConfig,
                storageValidator,
                configs
        );
    }

    @Test
    void testSave() {
        ArtifactRepository artifactRepository = mock(ArtifactRepository.class);
        ArrayList<String> stringList = new ArrayList<>();

        when(artifactRepository.save(any(), any()))
                .thenReturn(stringList);

        StorageService storageService = buildService(artifactRepository);

        ArrayList<MultipartFile> filesToStore = new ArrayList<>();
        List<String> result = storageService.save(
                filesToStore, "Module", "Tag", "42", new RequestInfo());

        assertSame(stringList, result);
        assertTrue(result.isEmpty());
        verify(artifactRepository).save(any(), any());
    }

    @Test
    void testRetrieve_FileNotFound_ShouldThrowException() throws IOException {
        ArtifactRepository artifactRepository = mock(ArtifactRepository.class);

        when(artifactRepository.find(any(), any()))
                .thenThrow(new CustomException("INVALID", "Invalid filestoreid or tenantid"));

        StorageService storageService = buildService(artifactRepository);

        assertThrows(
                CustomException.class,
                () -> storageService.retrieve("id", "tenant")
        );

        verify(artifactRepository).find(any(), any());
    }

    @Test
    void testRetrieveNewResource() throws IOException {
        ArtifactRepository artifactRepository = mock(ArtifactRepository.class);

        Resource resource = new Resource(
                "text/plain",
                "foo.txt",
                new ByteArrayResource("AAAAAAAA".getBytes()),
                "42",
                "File Size"
        );

        when(artifactRepository.find(any(), any()))
                .thenReturn(resource);

        StorageService storageService = buildService(artifactRepository);

        Resource result = storageService.retrieve("foo", "foo");

        assertSame(resource, result);
        verify(artifactRepository).find(any(), any());
    }

    @Test
    void testRetrieveByTag() {
        ArtifactRepository artifactRepository = mock(ArtifactRepository.class);

        when(artifactRepository.findByTag(any(), any()))
                .thenReturn(new ArrayList<>());

        StorageService storageService = buildService(artifactRepository);

        List<FileInfo> result = storageService.retrieveByTag("foo", "foo");

        assertTrue(result.isEmpty());
        verify(artifactRepository).findByTag(any(), any());
    }

    @Test
    void testRetrieveByTagMockRepo() {
        ArtifactRepository artifactRepository = mock(ArtifactRepository.class);
        ArrayList<FileInfo> fileInfoList = new ArrayList<>();

        when(artifactRepository.findByTag(any(), any()))
                .thenReturn(fileInfoList);

        StorageService storageService = buildService(artifactRepository);

        List<FileInfo> result = storageService.retrieveByTag("foo", "foo");

        assertSame(fileInfoList, result);
        assertTrue(result.isEmpty());
        verify(artifactRepository).findByTag(any(), any());
    }
}
