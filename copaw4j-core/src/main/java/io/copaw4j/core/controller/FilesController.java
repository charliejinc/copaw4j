package io.copaw4j.core.controller;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.nio.file.Path;
import java.nio.file.Paths;

@RestController
@RequestMapping("/api/files")
public class FilesController {

    @GetMapping("/preview/{filepath:path}")
    public ResponseEntity<FileSystemResource> previewFile(@PathVariable("filepath") String filepath) {
        Path path = Paths.get("/" + filepath).normalize();
        if (!path.toFile().isFile()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(new FileSystemResource(path.toFile()));
    }
}
