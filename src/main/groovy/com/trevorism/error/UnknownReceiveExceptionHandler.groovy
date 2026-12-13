package com.trevorism.error

import io.micronaut.context.annotation.Requires
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.HttpStatus
import io.micronaut.http.annotation.Produces
import io.micronaut.http.server.exceptions.ExceptionHandler
import jakarta.inject.Singleton

@Produces
@Singleton
@Requires(classes = [UnknownReceiveException, ExceptionHandler])
class UnknownReceiveExceptionHandler implements ExceptionHandler<UnknownReceiveException, HttpResponse> {

    @Override
    HttpResponse handle(HttpRequest request, UnknownReceiveException exception) {
        return HttpResponse.status(HttpStatus.UNPROCESSABLE_ENTITY).body([status: 422, message: exception.message])
    }
}
