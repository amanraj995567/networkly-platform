package com.aman.connectionservice.service;


import com.aman.connectionservice.entity.Person;
import com.aman.connectionservice.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectionService {

    private final PersonRepository personRepository;

    public List<Person>getFirstDegreeConnections(Long userId) {
        return personRepository.getFirstDegreeConnections(userId);
    }

}
