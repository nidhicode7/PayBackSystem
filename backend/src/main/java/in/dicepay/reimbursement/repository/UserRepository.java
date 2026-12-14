package in.dicepay.reimbursement.repository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import in.dicepay.reimbursement.model.User;

/*
    * Data-access layer for {@link User} entities.
    * @author Nidhishaa
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    @Override
    @NonNull
    <S extends User> S save(@NonNull S entity);
}
