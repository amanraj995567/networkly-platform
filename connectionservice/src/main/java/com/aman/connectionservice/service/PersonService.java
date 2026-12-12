package com.aman.connectionservice.service;

import com.aman.connectionservice.entity.Person;
import com.aman.connectionservice.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PersonService {

    private final PersonRepository personRepository;

    /**
     * Creates the graph node for a user. Idempotent: Kafka delivers at-least-once,
     * so if a person already exists for this userId the existing node is returned.
     */
    public Person createPerson(Long userId, String name) {
        if (userId == null) {
            throw new IllegalArgumentException("userId must not be null");
        }

        return personRepository.findByUserId(userId).orElseGet(() -> {
            Person person = new Person();
            person.setUserId(userId);
            person.setName(name);
            Person saved = personRepository.save(person);
            log.info("Created person node for userId {}", userId);
            return saved;
        });
    }
}
