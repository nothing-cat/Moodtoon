package com.moodtoon.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    @Transactional
    @Modifying
    @Query("update User u set u.passwordHash = :newHash where u.id = :id and u.passwordHash = :currentHash")
    int updatePasswordHash(@Param("id") UUID id, @Param("currentHash") String currentHash,
                           @Param("newHash") String newHash);

    @Modifying(clearAutomatically = true)
    @Query("update User u set u.nickname = :nickname where u.id = :id and (u.blocked = false or u.blockedUntil <= CURRENT_TIMESTAMP)")
    int updateNickname(@Param("id") UUID id, @Param("nickname") String nickname);
}
