package com.github.thomasandre84.repository;

import com.github.thomasandre84.domain.User;
import com.github.thomasandre84.domain.Work;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.Dependent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Dependent
public class WorkRepository implements PanacheRepositoryBase<Work, UUID> {
    public List<Work> listByOwner(User owner) {
        return list("owner", owner);
    }

    public Optional<Work> findByIdAndOwner(UUID id, User owner) {
        return find("id = ?1 and owner = ?2", id, owner).firstResultOptional();
    }
}
