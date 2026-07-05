package sn.samaouvrier.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.samaouvrier.dto.request.SuspendRequest;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.entity.User;
import sn.samaouvrier.enums.Role;
import sn.samaouvrier.exception.BusinessException;
import sn.samaouvrier.exception.ResourceNotFoundException;
import sn.samaouvrier.mapper.UserMapper;
import sn.samaouvrier.repository.UserRepository;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ClientService {

    private final UserRepository userRepository;
    private final UserMapper     userMapper;

    public PageResponse<UserResponse> getAllClients(Pageable pageable) {
        return PageResponse.of(
                userRepository.findByRole(Role.CLIENT, pageable)
                        .map(user -> userMapper.toResponse(user))
        );
    }

    @Transactional
    public UserResponse suspendClient(Long clientId, SuspendRequest req) {
        User user = getClient(clientId);
        if (user.isSuspended()) {
            throw new BusinessException("Ce client est déjà suspendu.");
        }
        user.setSuspended(true);
        user.setSuspensionReason(req.getReason());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse unsuspendClient(Long clientId) {
        User user = getClient(clientId);
        user.setSuspended(false);
        user.setSuspensionReason(null);
        return userMapper.toResponse(userRepository.save(user));
    }

    private User getClient(Long clientId) {
        return userRepository.findByIdAndRole(clientId, Role.CLIENT)
                .orElseThrow(() -> new ResourceNotFoundException("Client", clientId));
    }
}
