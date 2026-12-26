package com.moviecatalogue.catalogue_service.exception

class AlreadyExistsException(message: String) : RuntimeException(message)
class FailedPreconditionException(message: String) : RuntimeException(message)
class InvalidInputException(message: String) : RuntimeException(message)
class NotFoundException(message: String) : RuntimeException(message)