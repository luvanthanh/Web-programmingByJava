package com.smartsales.service;

import com.smartsales.entity.Role;
import com.smartsales.repository.RoleRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public Role createRole(Role role) {
        return roleRepository.save(role);
    }

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Role getRoleById(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy role với id: " + id
                        )
                );
    }

    public Role updateRole(Long id, Role role) {

        Role existingRole = roleRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Không tìm thấy role với id: " + id
                        )
                );

        existingRole.setName(role.getName());
        existingRole.setDescription(role.getDescription());

        return roleRepository.save(existingRole);
    }

    public void deleteRole(Long id) {

        if (!roleRepository.existsById(id)) {
            throw new RuntimeException(
                    "Không tìm thấy role với id: " + id
            );
        }

        roleRepository.deleteById(id);
    }
}