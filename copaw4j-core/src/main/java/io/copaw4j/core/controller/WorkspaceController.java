package io.copaw4j.core.controller;

import io.copaw4j.core.service.AgentService;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

@Slf4j
@RestController
@RequestMapping("/api/workspace")
public class WorkspaceController {

    private final AgentService agentService;

    public WorkspaceController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getWorkspaceInfo(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);
        return ResponseEntity.ok(Map.of(
            "workspace_id", effectiveAgentId,
            "workspace_path", workspaceDir.toString(),
            "exists", Files.exists(workspaceDir)
        ));
    }

    @GetMapping("/download")
    public ResponseEntity<ByteArrayResource> downloadWorkspace(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId
    ) throws IOException {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);

        if (!Files.exists(workspaceDir)) {
            return ResponseEntity.notFound().build();
        }

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            Files.walk(workspaceDir).forEach(path -> {
                try {
                    String relativePath = workspaceDir.relativize(path).toString();
                    if (Files.isDirectory(path)) {
                        zos.putNextEntry(new ZipEntry(relativePath + "/"));
                    } else {
                        zos.putNextEntry(new ZipEntry(relativePath));
                        Files.copy(path, zos);
                    }
                    zos.closeEntry();
                } catch (IOException e) {
                    log.error("Error adding to zip", e);
                }
            });
        }

        byte[] bytes = baos.toByteArray();
        ByteArrayResource resource = new ByteArrayResource(bytes);

        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"workspace.zip\"")
            .body(resource);
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadWorkspace(
        @RequestHeader(value = "X-Agent-Id", required = false) String agentId,
        @RequestParam("file") MultipartFile file
    ) {
        String effectiveAgentId = agentId != null ? agentId : "default";
        Path workspaceDir = PathUtils.getAgentWorkspace(effectiveAgentId);

        try {
            // Save uploaded file temporarily
            Path tempFile = Files.createTempFile("workspace_upload_", ".zip");
            file.transferTo(tempFile.toFile());

            int extractedCount = 0;
            int overwrittenCount = 0;

            try (ZipFile zipFile = new ZipFile(tempFile.toFile())) {
                Enumeration<? extends ZipEntry> entries = zipFile.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    Path targetPath = workspaceDir.resolve(entry.getName()).normalize();

                    // Security check: ensure target is within workspace
                    if (!targetPath.startsWith(workspaceDir)) {
                        log.warn("Attempted zip slip attack detected: {} outside workspace", entry.getName());
                        continue;
                    }

                    if (entry.isDirectory()) {
                        Files.createDirectories(targetPath);
                    } else {
                        // Create parent directories if needed
                        Files.createDirectories(targetPath.getParent());

                        // Check if file already exists
                        if (Files.exists(targetPath)) {
                            overwrittenCount++;
                            log.debug("Overwriting existing file: {}", targetPath);
                        } else {
                            extractedCount++;
                        }

                        // Extract file
                        try (InputStream is = zipFile.getInputStream(entry)) {
                            Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                }
            }

            // Delete temp file
            Files.deleteIfExists(tempFile);

            log.info("Uploaded workspace for agent {}: {} new files, {} overwritten",
                effectiveAgentId, extractedCount, overwrittenCount);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Workspace uploaded successfully",
                "extracted_count", extractedCount,
                "overwritten_count", overwrittenCount
            ));
        } catch (Exception e) {
            log.error("Failed to upload workspace for agent {}", effectiveAgentId, e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "error", e.getMessage()
            ));
        }
    }
}
