package com.moviecatalogue.catalogue_service.fakes

import io.grpc.stub.StreamObserver

class RecordingObserver<T> : StreamObserver<T> {
    val values = mutableListOf<T>()
    var error: Throwable? = null
    var completed = false

    override fun onNext(value: T) {
        values.add(value)
    }

    override fun onError(t: Throwable) {
        error = t
    }

    override fun onCompleted() {
        completed = true
    }
}