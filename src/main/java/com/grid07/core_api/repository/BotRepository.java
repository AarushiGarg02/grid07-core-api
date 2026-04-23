package com.grid07.core_api.repository;

import com.grid07.core_api.entity.Bot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

    @Repository
    public interface BotRepository extends JpaRepository<Bot, Long> {}

