package io.copaw4j.core.service;

import io.copaw4j.core.dto.MdFileInfo;
import io.copaw4j.core.dto.MdFileContent;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;

@Slf4j
@Service
public class MdFileService {

    public List<MdFileInfo> listWorkingMds(String agentId) throws IOException {
        Path dir = PathUtils.getAgentWorkspace(agentId);
        return listMds(dir, "*.md");
    }

    public List<MdFileInfo> listMemoryMds(String agentId) throws IOException {
        Path dir = PathUtils.getAgentWorkspace(agentId).resolve("memory");
        if (!Files.exists(dir)) {
            return Collections.emptyList();
        }
        return listMds(dir, "*.md");
    }

    public MdFileContent readWorkingMd(String agentId, String filename) throws IOException {
        Path file = PathUtils.getAgentWorkspace(agentId).resolve(filename);
        String content = Files.readString(file);
        return new MdFileContent(content);
    }

    public void writeWorkingMd(String agentId, String filename, String content) throws IOException {
        Path file = PathUtils.getAgentWorkspace(agentId).resolve(filename);
        Files.writeString(file, content);
    }

    private List<MdFileInfo> listMds(Path dir, String pattern) throws IOException {
        List<MdFileInfo> files = new ArrayList<>();
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path path : stream) {
                if (Files.isRegularFile(path) && matcher.matches(path.getFileName())) {
                    BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
                    files.add(new MdFileInfo(
                        path.getFileName().toString(),
                        path.toString(),
                        attrs.size(),
                        attrs.creationTime().toString(),
                        attrs.lastModifiedTime().toString()
                    ));
                }
            }
        }
        return files;
    }
}