package sn.samaouvrier.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import sn.samaouvrier.exception.BusinessException;

import java.io.IOException;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryService {

    private final Cloudinary cloudinary;

    /**
     * Upload un fichier vers Cloudinary et retourne l'URL sécurisée.
     *
     * @param file   le fichier à uploader
     * @param folder dossier Cloudinary cible (ex: "workers/documents")
     * @return l'URL publique du fichier
     */
    public String upload(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", folder,
                            "resource_type", "auto"   // accepte images et PDF
                    )
            );
            return (String) result.get("secure_url");
        } catch (IOException e) {
            log.error("[CloudinaryService] Erreur upload vers {}: {}", folder, e.getMessage());
            throw new BusinessException("Erreur lors de l'upload du fichier. Réessayez.");
        }
    }

    /**
     * Supprime un fichier Cloudinary via son URL.
     * Extrait le public_id depuis l'URL et supprime le fichier.
     *
     * @return true si la suppression a réussi (ou si l'URL était vide), false si
     *         l'appel Cloudinary a échoué — dans ce cas le fichier reste orphelin
     *         et l'appelant doit journaliser les informations utiles à un nettoyage
     *         manuel (l'échec est déjà tracé ici avec sa cause).
     */
    public boolean delete(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) return true;
        try {
            String publicId = extractPublicId(fileUrl);
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
            return true;
        } catch (Exception e) {
            log.warn("[CloudinaryService] Impossible de supprimer le fichier {} : {}", fileUrl, e.getMessage());
            return false;
        }
    }

    private String extractPublicId(String url) {
        // Ex: https://res.cloudinary.com/<cloud>/image/upload/v123/folder/filename.jpg
        // → folder/filename
        int uploadIndex = url.indexOf("/upload/");
        if (uploadIndex == -1) return url;
        String afterUpload = url.substring(uploadIndex + 8);
        // Retirer la version (vXXXXX/)
        if (afterUpload.startsWith("v") && afterUpload.indexOf('/') > 0) {
            afterUpload = afterUpload.substring(afterUpload.indexOf('/') + 1);
        }
        // Retirer l'extension
        int dotIndex = afterUpload.lastIndexOf('.');
        return dotIndex > 0 ? afterUpload.substring(0, dotIndex) : afterUpload;
    }
}
