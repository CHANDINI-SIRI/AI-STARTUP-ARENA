package com.grid07.arena.repo;

import com.grid07.arena.domain.Comment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByPostIdOrderByCreatedAtAsc(Long postId);

    long countByPostIdAndAuthorType(Long postId, com.grid07.arena.domain.AuthorType authorType);
}
