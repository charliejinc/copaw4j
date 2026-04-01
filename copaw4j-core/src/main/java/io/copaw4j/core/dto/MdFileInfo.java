package io.copaw4j.core.dto;

public record MdFileInfo(
    String filename,
    String path,
    long size,
    String createdTime,
    String modifiedTime
) {}