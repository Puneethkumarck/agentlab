package com.agentlab.repodesk.infrastructure.client.github;

import org.jspecify.annotations.Nullable;

record FolderItem(String type, String path, @Nullable Long size) {}
