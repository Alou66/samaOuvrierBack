package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import sn.samaouvrier.dto.request.UpdateAccountDto;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.entity.WorkerProfile;
import sn.samaouvrier.enums.Role;
import sn.samaouvrier.exception.ConflictException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.mapper.UserMapper;
import sn.samaouvrier.repository.UserRepository;
import sn.samaouvrier.repository.WorkerProfileRepository;
import sn.samaouvrier.util.SecurityUtils;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AccountService {

    private final UserRepository          userRepository;
    private final WorkerProfileRepository workerProfileRepository;
    private final CloudinaryService       cloudinaryService;
    private final UserMapper              userMapper;
    private final MetierService           metierService;

    public UserResponse getMe() {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        WorkerProfile wp = user.getRole() == Role.WORKER
                ? workerProfileRepository.findById(userId).orElse(null)
                : null;
        return userMapper.toFullResponse(user, wp);
    }

    @Transactional
    public UserResponse updateMe(UpdateAccountDto dto) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));

        if (!user.getEmail().equalsIgnoreCase(dto.getEmail())) {
            if (userRepository.existsByEmail(dto.getEmail())) {
                throw new ConflictException("Cet email est déjà utilisé par un autre compte.");
            }
        }

        user.setNom(dto.getNom());
        user.setEmail(dto.getEmail());
        if (dto.getTelephone() != null) user.setTelephone(dto.getTelephone());
        if (dto.getVille()     != null) user.setVille(dto.getVille());
        userRepository.save(user);

        WorkerProfile wp = null;
        if (user.getRole() == Role.WORKER) {
            wp = workerProfileRepository.findById(userId).orElse(null);
            if (wp != null) {
                if (dto.getMetier()            != null) {
                    metierService.validateMetierExists(dto.getMetier());
                    wp.setMetier(dto.getMetier());
                }
                if (dto.getDescription()       != null) wp.setDescription(dto.getDescription());
                if (dto.getYearsOfExperience() != null) wp.setYearsOfExperience(dto.getYearsOfExperience());
                if (dto.getLanguages()         != null) {
                    wp.getLanguages().clear();
                    wp.getLanguages().addAll(dto.getLanguages());
                }
                wp = workerProfileRepository.save(wp);
            }
        }

        return userMapper.toFullResponse(user, wp);
    }

    @Transactional
    public UserResponse updatePhoto(MultipartFile file) {
        Long userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));

        if (user.getPhotoProfilUrl() != null) {
            cloudinaryService.delete(user.getPhotoProfilUrl());
        }

        user.setPhotoProfilUrl(cloudinaryService.upload(file, "samaouvrier/profiles"));
        userRepository.save(user);

        WorkerProfile wp = user.getRole() == Role.WORKER
                ? workerProfileRepository.findById(userId).orElse(null)
                : null;
        return userMapper.toFullResponse(user, wp);
    }
}
