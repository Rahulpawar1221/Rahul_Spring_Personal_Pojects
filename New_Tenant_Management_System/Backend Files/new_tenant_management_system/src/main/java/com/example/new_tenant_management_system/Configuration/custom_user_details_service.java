package com.example.new_tenant_management_system.Configuration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.new_tenant_management_system.Entity.user_entity;
import com.example.new_tenant_management_system.Repository.user_repository;

@Service
public class custom_user_details_service implements UserDetailsService {

    @Autowired
    private user_repository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        user_entity user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        return new custom_user_details(user);
    }
}