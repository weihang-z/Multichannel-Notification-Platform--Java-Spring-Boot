package org.example.notifyplatform.repositories;


import org.example.notifyplatform.entities.InAppMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InAppMessageRepo extends JpaRepository<InAppMessage, Long> {}