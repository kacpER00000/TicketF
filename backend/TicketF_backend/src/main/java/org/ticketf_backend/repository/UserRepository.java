package org.ticketf_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.ticketf_backend.model.User;

@Repository
public interface UserRepository extends JpaRepository<User,Long> {
}
