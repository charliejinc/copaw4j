package io.copaw4j.core.model;

import lombok.Data;
import java.util.List;

@Data
public class ToolsConfig {
    private List<String> enabled;
    private List<String> disabled;
}
