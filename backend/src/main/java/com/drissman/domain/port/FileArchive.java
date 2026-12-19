package com.drissman.domain.port;

import java.util.UUID;

/** Archivage externe des fichiers téléversés (Kernel file-core). Best-effort, en arrière-plan. */
public interface FileArchive {

    void archiveInBackground(UUID uploaderUserId, byte[] bytes, String filename,
                             String contentType, String documentType);
}
