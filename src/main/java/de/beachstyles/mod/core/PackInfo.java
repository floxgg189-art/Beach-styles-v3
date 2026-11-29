package de.beachstyles.mod.core;

import net.minecraft.util.Identifier;
import java.nio.file.Path;
import java.util.Set;

public record PackInfo(
    String id,
    String displayName,
    Path sourcePath,
    boolean isDirectory,
    Set<Category> categories,
    Identifier iconId
) {}
