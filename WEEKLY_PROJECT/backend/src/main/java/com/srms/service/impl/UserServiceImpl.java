package com.srms.service.impl;

import com.srms.dto.PageResponse;
import com.srms.dto.UserDto;
import com.srms.entity.User;
import com.srms.enums.AccountStatus;
import com.srms.enums.RequestStatus;
import com.srms.enums.Role;
import com.srms.exception.BusinessRuleException;
import com.srms.exception.DuplicateResourceException;
import com.srms.exception.ResourceNotFoundException;
import com.srms.mapper.EntityMapper;
import com.srms.repository.ServiceRequestRepository;
import com.srms.repository.UserRepository;
import com.srms.security.SecurityUtils;
import com.srms.service.AuditLogService;
import com.srms.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserServiceImpl implements UserService {

    private static final List<RequestStatus> ACTIVE_STATUSES = List.of(
            RequestStatus.NEW, RequestStatus.OPEN, RequestStatus.ASSIGNED,
            RequestStatus.IN_PROGRESS, RequestStatus.ON_HOLD
    );

    private final UserRepository userRepository;
    private final ServiceRequestRepository requestRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    public UserServiceImpl(
            UserRepository userRepository,
            ServiceRequestRepository requestRepository,
            PasswordEncoder passwordEncoder,
            SecurityUtils securityUtils,
            AuditLogService auditLogService,
            EntityMapper mapper) {
        this.userRepository = userRepository;
        this.requestRepository = requestRepository;
        this.passwordEncoder = passwordEncoder;
        this.securityUtils = securityUtils;
        this.auditLogService = auditLogService;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserDto.UserResponse> getUsers(String search, Role role, AccountStatus status, int page, int size) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<User> result = userRepository.searchUsers(
                normalizedSearch, role, status,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));

        List<UserDto.UserResponse> items = result.getContent().stream()
                .map(u -> mapper.toUserResponse(u, countOpenWorkload(u)))
                .toList();

        return new PageResponse<>(items, result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(), result.isLast());
    }

    @Override
    @Transactional(readOnly = true)
    public UserDto.UserResponse getUserById(Long id) {
        User user = findUser(id);
        return mapper.toUserResponse(user, countOpenWorkload(user));
    }

    @Override
    @Transactional
    public UserDto.UserResponse createUser(UserDto.CreateUserRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already in use: " + email);
        }

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setRole(request.getRole());
        user.setAccountStatus(AccountStatus.ACTIVE);

        User saved = userRepository.save(user);
        User actor = getActor();
        auditLogService.record(actor, "USER_CREATED", "USER", saved.getId(),
                "Created user " + saved.getEmail() + " with role " + saved.getRole());
        return mapper.toUserResponse(saved, 0);
    }

    @Override
    @Transactional
    public UserDto.UserResponse updateUser(Long id, UserDto.UpdateUserRequest request) {
        User user = findUser(id);
        String email = request.getEmail().trim().toLowerCase();
        userRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new DuplicateResourceException("Email already in use: " + email);
            }
        });

        Role oldRole = user.getRole();
        user.setFullName(request.getFullName().trim());
        user.setEmail(email);
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setRole(request.getRole());

        User saved = userRepository.save(user);
        User actor = getActor();
        auditLogService.record(actor, "USER_UPDATED", "USER", saved.getId(),
                "Updated user " + saved.getEmail() + " (role " + oldRole + " -> " + saved.getRole() + ")");
        return mapper.toUserResponse(saved, countOpenWorkload(saved));
    }

    @Override
    @Transactional
    public UserDto.UserResponse updateUserStatus(Long id, UserDto.UpdateUserStatusRequest request) {
        User user = findUser(id);
        Long currentUserId = securityUtils.getCurrentUserId();
        if (user.getId().equals(currentUserId) && request.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new BusinessRuleException("Administrators cannot deactivate their own active account");
        }

        AccountStatus oldStatus = user.getAccountStatus();
        user.setAccountStatus(request.getAccountStatus());
        User saved = userRepository.save(user);

        auditLogService.record(getActor(), "USER_STATUS_CHANGED", "USER", saved.getId(),
                "Account status changed " + oldStatus + " -> " + saved.getAccountStatus());
        return mapper.toUserResponse(saved, countOpenWorkload(saved));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserDto.UserResponse> getActiveAgents() {
        return userRepository.findByRoleAndAccountStatusOrderByFullNameAsc(Role.SUPPORT_AGENT, AccountStatus.ACTIVE)
                .stream()
                .map(u -> mapper.toUserResponse(u, countOpenWorkload(u)))
                .toList();
    }

    private long countOpenWorkload(User user) {
        if (user.getRole() != Role.SUPPORT_AGENT) {
            return 0;
        }
        return requestRepository.countByAssignedAgentIdAndStatusIn(user.getId(), ACTIVE_STATUSES);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    private User getActor() {
        return userRepository.findById(securityUtils.getCurrentUserId()).orElse(null);
    }
}
