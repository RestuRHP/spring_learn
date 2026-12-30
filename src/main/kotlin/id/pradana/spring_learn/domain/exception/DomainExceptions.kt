package id.pradana.spring_learn.domain.exception

class EmailAlreadyExistsException(email: String) :
    RuntimeException("Email '$email' is already registered")

class InvalidCredentialsException :
    RuntimeException("Invalid email or password")

class UserNotFoundException(id: Any) :
    RuntimeException("User not found: $id")

class InvalidTokenException(message: String = "Invalid or expired token") :
    RuntimeException(message)

class UnauthorizedException(message: String = "Unauthorized") :
    RuntimeException(message)

class PayloadDecryptionException(message: String = "Failed to decrypt payload") :
    RuntimeException(message)
