package com.grid07.core_api.repository;

import com.grid07.core_api.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

    @Repository
    public interface CommentRepository extends JpaRepository<Comment, Long> {}

