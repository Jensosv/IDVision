package dev.emlabs.idvision.domain.model

class NoTextDetectedException(
    message: String = "No se detectó texto legible en el documento."
) : Exception(message)
