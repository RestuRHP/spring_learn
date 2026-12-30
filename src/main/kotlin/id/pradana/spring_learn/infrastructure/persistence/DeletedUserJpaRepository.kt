package id.pradana.spring_learn.infrastructure.persistence

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface DeletedUserJpaRepository : JpaRepository<DeletedUserEntity, UUID>
