package com.grid07.arena.repo;

import com.grid07.arena.domain.ArenaUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<ArenaUser, Long> {
}
