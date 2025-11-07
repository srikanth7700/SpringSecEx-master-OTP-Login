package com.practice.SpringSecEx.service;

import com.practice.SpringSecEx.model.Users;
import com.practice.SpringSecEx.repo.UserRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class UserService {

    @Autowired
    private UserRepo repo;

    public Users register(Users user) {
        return repo.save(user);

    }


    public List<Users> getalltheuser() {
        return repo.findAll();
    }
}
