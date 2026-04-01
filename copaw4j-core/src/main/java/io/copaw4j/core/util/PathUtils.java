package io.copaw4j.core.util;

import java.nio.file.Path;
import java.nio.file.Paths;

public class PathUtils {
    private static final String COPAW4J_HOME = ".copaw4j";
    private static final String WORKSPACES = "workspaces";

    public static Path getHomeDir() {
        return Paths.get(System.getProperty("user.home"), COPAW4J_HOME);
    }

    public static Path getConfigDir() {
        return getHomeDir();
    }

    public static Path getWorkspaceDir() {
        return getHomeDir().resolve(WORKSPACES);
    }

    public static Path getAgentWorkspace(String agentId) {
        return getWorkspaceDir().resolve(agentId);
    }
}
