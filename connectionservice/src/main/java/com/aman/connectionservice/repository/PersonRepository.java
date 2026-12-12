package com.aman.connectionservice.repository;

import com.aman.connectionservice.entity.Person;
import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PersonRepository extends Neo4jRepository<Person, Long> {

    Optional<Person> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    // A connection is stored as one CONNECTED_TO relationship; match it in either direction.
    @Query("""
        MATCH (a:Person {userId: $userId})-[:CONNECTED_TO]-(b:Person)
        RETURN DISTINCT b
        """)
    List<Person> getFirstDegreeConnections(@Param("userId") Long userId);

    @Query("""
        MATCH (sender:Person)-[:REQUESTED_TO]->(receiver:Person {userId: $userId})
        RETURN sender
        """)
    List<Person> getPendingRequests(@Param("userId") Long userId);

    @Query("""
        MATCH (sender:Person {userId: $senderId})-[r:REQUESTED_TO]->(receiver:Person {userId: $receiverId})
        RETURN count(r) > 0
        """)
    boolean connectionRequestExists(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);

    @Query("""
        MATCH (a:Person {userId: $userId1})-[r:CONNECTED_TO]-(b:Person {userId: $userId2})
        RETURN count(r) > 0
        """)
    boolean alreadyConnected(@Param("userId1") Long userId1, @Param("userId2") Long userId2);

    @Query("""
        MATCH (sender:Person {userId: $senderId}), (receiver:Person {userId: $receiverId})
        MERGE (sender)-[:REQUESTED_TO]->(receiver)
        """)
    void addConnectionRequest(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);

    @Query("""
        MATCH (sender:Person {userId: $senderId})-[r:REQUESTED_TO]->(receiver:Person {userId: $receiverId})
        DELETE r
        MERGE (sender)-[:CONNECTED_TO]->(receiver)
        """)
    void acceptConnectionRequest(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);

    @Query("""
        MATCH (sender:Person {userId: $senderId})-[r:REQUESTED_TO]->(receiver:Person {userId: $receiverId})
        DELETE r
        """)
    void rejectConnectionRequest(@Param("senderId") Long senderId, @Param("receiverId") Long receiverId);
}
