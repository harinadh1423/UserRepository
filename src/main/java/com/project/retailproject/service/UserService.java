package com.project.retailproject.service;

import com.project.retailproject.clients.AuditLogClient;
import com.project.retailproject.db.UserRepository;
import com.project.retailproject.dto.AuditLogRequestDTO;
import com.project.retailproject.dto.UserRequestDTO;
import com.project.retailproject.dto.UserResponseDTO;
import com.project.retailproject.exception.BadRequestException;
import com.project.retailproject.exception.ResourceNotFoundException;
import com.project.retailproject.model.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogClient auditLogClient;

    public UserResponseDTO insertUser(UserRequestDTO dto) {
        if (userRepository.existsByEmail(dto.getEmail())) {
            sendAuditLog(
                    "User.CREATE_FAILED | Error: Duplicate email: " + dto.getEmail(),
                    null, null
            );
            throw new BadRequestException("Email already registered: " + dto.getEmail());
        }

        User user = mapToEntity(dto);
//        user.setStatus("ACTIVE");
        User saved = userRepository.save(user);

        sendAuditLog(
                "User.CREATE_SUCCESS | UserID: " + saved.getUserId()
                        + " | Name: " + saved.getUserName()
                        + " | Role: " + saved.getRole()
                        + " | Email: " + saved.getEmail(),
                saved.getUserId(),
                saved.getUserName()
        );

        return mapToDTO(saved);
    }

    public UserResponseDTO updateUser(Long id, UserRequestDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with ID: " + id));

        String before = "Name: " + user.getUserName()
                + " | Role: " + user.getRole()
                + " | Phone: " + user.getPhoneNumber();

        user.setUserName(dto.getUserName());
        user.setRole(dto.getRole());
        user.setPhoneNumber(dto.getPhoneNumber());

        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            user.setPassword(dto.getPassword());
        }

        User saved = userRepository.save(user);

        sendAuditLog(
                "User.UPDATE_SUCCESS | UserID: " + id
                        + " | Before: " + before
                        + " | After: Name: " + dto.getUserName()
                        + " | Role: " + dto.getRole()
                        + " | Phone: " + dto.getPhoneNumber(),
                saved.getUserId(),
                saved.getUserName()
        );

        return mapToDTO(saved);
    }

    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with ID: " + id));

        userRepository.deleteById(id);

        sendAuditLog(
                "User.DELETE_SUCCESS | UserID: " + id
                        + " | Name: " + user.getUserName()
                        + " | Email: " + user.getEmail()
                        + " | Role: " + user.getRole(),
                user.getUserId(),
                user.getUserName()
        );
    }

    public UserResponseDTO getUser(Long id) {
        return mapToDTO(userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with ID: " + id)));
    }

    public UserResponseDTO getUserByEmail(String email) {
        return mapToDTO(userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with email: " + email)));
    }

    public List<UserResponseDTO> getUsers() {
        return userRepository.findAll().stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

    public List<UserResponseDTO> getUsersByRole(String role) {
        return userRepository.findByRole(role).stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

//    public List<UserResponseDTO> getUsersByStatus(String status) {
//        return userRepository.findByStatus(status).stream()
//                .map(this::mapToDTO).collect(Collectors.toList());
//    }

    public Page<UserResponseDTO> getAllUserPaginated(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::mapToDTO);
    }

//    public UserResponseDTO approveUser(Long id) {
//        User user = userRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "User not found with ID: " + id));
//
//        if (!"PENDING".equals(user.getStatus())) {
//            throw new BadRequestException(
//                    "User is not PENDING. Current status: " + user.getStatus());
//        }
//
//        user.setStatus("ACTIVE");
//        User saved = userRepository.save(user);
//
//        sendAuditLog(
//                "User.APPROVE_SUCCESS | UserID: " + id
//                        + " | Name: " + user.getUserName()
//                        + " | Email: " + user.getEmail()
//                        + " | Status: ACTIVE",
//                user.getUserId(),
//                user.getUserName()
//        );
//
//        return mapToDTO(saved);
//    }
//
//    public UserResponseDTO rejectUser(Long id) {
//        User user = userRepository.findById(id)
//                .orElseThrow(() -> new ResourceNotFoundException(
//                        "User not found with ID: " + id));
//
//        if (!"PENDING".equals(user.getStatus())) {
//            throw new BadRequestException(
//                    "User is not PENDING. Current status: " + user.getStatus());
//        }
//
//        user.setStatus("REJECTED");
//        User saved = userRepository.save(user);
//
//        sendAuditLog(
//                "User.REJECT_SUCCESS | UserID: " + id
//                        + " | Name: " + user.getUserName()
//                        + " | Email: " + user.getEmail()
//                        + " | Status: REJECTED",
//                user.getUserId(),
//                user.getUserName()
//        );
//
//        return mapToDTO(saved);
//    }

    // Sends audit log to AuditLogService via FeignClient
    private void sendAuditLog(String action, Long userId, String userName) {
        try {
            AuditLogRequestDTO dto = new AuditLogRequestDTO();
            dto.setAction(action);
            dto.setUserId(userId);
            dto.setUserName(userName);
            auditLogClient.createAuditLog(dto);
        } catch (Exception e) {
            System.err.println("AuditLog service unavailable: " + e.getMessage());
        }
    }

    private User mapToEntity(UserRequestDTO dto) {
        User user = new User();
        user.setUserName(dto.getUserName());
        user.setEmail(dto.getEmail());
        user.setRole(dto.getRole());
        user.setPhoneNumber(dto.getPhoneNumber());
        user.setPassword(dto.getPassword());
        return user;
    }

    private UserResponseDTO mapToDTO(User u) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setUserId(u.getUserId());
        dto.setUserName(u.getUserName());
        dto.setEmail(u.getEmail());
        dto.setRole(u.getRole());
        dto.setPhoneNumber(u.getPhoneNumber());
//        dto.setStatus(u.getStatus());
        return dto;
    }
}