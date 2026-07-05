package sn.samaouvrier.mapper;

import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.dto.response.WorkerProfileResponse;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.entity.WorkerProfile;

@Mapper
public interface UserMapper {

    // ── User → UserResponse (sans profil ouvrier) ─────────────────────────────

    @Mapping(target = "workerProfile", ignore = true)
    UserResponse toResponse(User user);

    // ── WorkerProfile → WorkerProfileResponse (vue publique — sans documents) ─

    @Mapping(target = "pieceIdentiteRectoUrl", ignore = true)
    @Mapping(target = "pieceIdentiteVersoUrl", ignore = true)
    @Mapping(target = "certificatUrl",         ignore = true)
    WorkerProfileResponse toPublicProfileResponse(WorkerProfile wp);

    // ── WorkerProfile → WorkerProfileResponse (vue complète — avec documents) ─

    WorkerProfileResponse toFullProfileResponse(WorkerProfile wp);

    // ── Combiné : User + WorkerProfile (vue publique) ─────────────────────────

    default UserResponse toPublicResponse(User user, WorkerProfile wp) {
        UserResponse response = toResponse(user);
        if (wp != null) {
            response.setWorkerProfile(toPublicProfileResponse(wp));
        }
        return response;
    }

    // ── Combiné : User + WorkerProfile (vue admin / soi-même avec documents) ──

    default UserResponse toFullResponse(User user, WorkerProfile wp) {
        UserResponse response = toResponse(user);
        if (wp != null) {
            response.setWorkerProfile(toFullProfileResponse(wp));
        }
        return response;
    }
}
