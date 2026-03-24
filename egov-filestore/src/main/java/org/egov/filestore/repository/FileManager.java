package org.egov.filestore.repository;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import org.egov.filestore.persistence.entity.Artifact;
import org.springframework.core.io.Resource;

public interface FileManager {

    void save(String path, byte[] content) throws IOException;

    Resource retrieve(String path) throws IOException;

    Map<String, String> getUrls(List<Artifact> artifacts);
}
