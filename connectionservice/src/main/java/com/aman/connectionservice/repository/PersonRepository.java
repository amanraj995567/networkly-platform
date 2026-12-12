package com.aman.connectionservice.repository;

import com.aman.connectionservice.entity.Person;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PersonRepository extends Neo4jRepository<Person, Long> {

    Optional<Person> findByUserId(Long userId);
    @Query("""
        MATCH (a:Person {userId: $userId})-[:CONNECTED_TO]->(b:Person)
        RETURN b
        """)
    List<Person> getFirstDegreeConnections(@Param("userId") Long userId);
}
