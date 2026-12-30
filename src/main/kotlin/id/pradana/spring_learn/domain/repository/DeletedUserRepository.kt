package id.pradana.spring_learn.domain.repository

import id.pradana.spring_learn.domain.model.DeletedUser

interface DeletedUserRepository {
    fun save(deletedUser: DeletedUser): DeletedUser
}
