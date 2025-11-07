package com.practice.SpringSecEx.service;

import com.practice.SpringSecEx.model.UserPrincipal;
import com.practice.SpringSecEx.model.Users;
import com.practice.SpringSecEx.repo.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MyUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepo repo;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {

        Optional<Users> userOptional = repo.findByUsername(username);  // ✅ Changed to Optional

        if (!userOptional.isPresent()) {  // ✅ Check if present
            System.out.println("User not found");
            throw new UsernameNotFoundException("Username not found");
        }

        Users user = userOptional.get();  // ✅ Extract Users from Optional
        return new UserPrincipal(user);
    }
}
