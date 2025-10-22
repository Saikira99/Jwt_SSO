package com.example.jwtsso.service;

import com.example.jwtsso.model.UserModel;
import com.example.jwtsso.repository.UserRepositoryJdbc;
import com.example.jwtsso.repository.UserRoleRepositoryJdbc;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class UserService {

    private final UserRepositoryJdbc userRepositoryJdbc;
    private final UserRoleRepositoryJdbc userRoleRepositoryJdbc;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserService(UserRepositoryJdbc userRepositoryJdbc,
                       UserRoleRepositoryJdbc userRoleRepositoryJdbc,
                       BCryptPasswordEncoder passwordEncoder) {
        this.userRepositoryJdbc = userRepositoryJdbc;
        this.userRoleRepositoryJdbc = userRoleRepositoryJdbc;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<UserModel> findByUsername(String username) {
        return userRepositoryJdbc.findByUsername(username);
    }

    public Optional<UserModel> findById(UUID id) {
        return userRepositoryJdbc.findById(id);
    }

    /**
     * Create a user (useful for self-register or admin register).
     * This method does not restrict who calls it — controller handles authorization.
     */
    public UserModel createUser(String username, String rawPassword, String email) {
        UserModel u = new UserModel();
        u.setUsername(username);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setEmail(email);
        u.setEnabled(true);
        userRepositoryJdbc.save(u);
        return u;
    }

    /**
     * Admin creates a user and assigns roles atomically (roles should already exist in roles table).
     */
    public UserModel createUserByAdmin(String username, String rawPassword, String email, List<String> roles) {
        UserModel created = createUser(username, rawPassword, email);
        UUID id = created.getId();
        if (roles != null) {
            // Validate and store role names (roles expected with 'ROLE_' prefix)
            for (String role : roles) {
                userRoleRepositoryJdbc.addRoleToUser(id, role);
            }
        }
        return created;
    }

    public boolean checkPassword(String rawPassword, String encoded) {
        return passwordEncoder.matches(rawPassword, encoded);
    }

    /**
     * Load roles (strings like ROLE_TOOL_ADMIN) for given username
     */
    public List<String> getRolesByUsername(String username) {
        var roles = userRoleRepositoryJdbc.findRolesByUsername(username);
        return roles == null ? Collections.emptyList() : roles;
    }
    public List<Map<String, Object>> getAllUsersWithRoles() {
        List<UserModel> allUsers = userRepositoryJdbc.findAll();
        List<Map<String, Object>> result = new ArrayList<>();

        for (UserModel user : allUsers) {
            List<String> roles = userRoleRepositoryJdbc.findRolesByUsername(user.getUsername());

            Map<String, Object> userMap = new LinkedHashMap<>();
            userMap.put("id", user.getId());
            userMap.put("username", user.getUsername());
            userMap.put("email", user.getEmail());
            userMap.put("enabled", user.isEnabled());
            userMap.put("roles", roles != null ? roles : Collections.emptyList());

            result.add(userMap);
        }
        return result;
    }

}
