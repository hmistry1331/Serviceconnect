package com.labourproject.project.repositories;

import com.labourproject.project.entity.Worker;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface WorkerRepository extends JpaRepository<Worker, Integer> {
   
      @EntityGraph(attributePaths = "user")
      Optional<Worker> findByUserId(int userId);

      @EntityGraph(attributePaths = "user")
      @Override
      Optional<Worker> findById(Integer id);

    @EntityGraph(attributePaths = "user")
    List<Worker> findByVerificationStatus(String verificationStatus);
    
    List<Worker> findByTradeCategoryAndVerificationStatusAndIsAvailable(
            String tradeCategory,
            String verificationStatus,
            boolean isAvailable
    );
}
