package com.mradopciones.backend.services;

import com.mradopciones.backend.entities.Imagen;
import com.mradopciones.backend.repositories.ImagenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final Path directorio;
    private final ImagenRepository imagenRepository;

    public FileStorageService(@Value("${app.uploads-dir:./uploads}") String carpeta,
                              ImagenRepository imagenRepository) {
        this.imagenRepository = imagenRepository;
        // La carpeta solo se conserva para servir fotos antiguas (/uploads/...).
        this.directorio = Path.of(carpeta).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directorio);
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo crear la carpeta de imágenes: " + this.directorio, e);
        }
    }

    public Path getDirectorio() {
        return directorio;
    }

    /**
     * Guarda la imagen en la base de datos y devuelve su ruta pública relativa,
     * por ejemplo /api/imagenes/3f2a...jpg. Así las fotos sobreviven a los redeploys.
     */
    public String guardarImagen(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se recibió ninguna imagen");
        }

        String tipo = archivo.getContentType();
        String extension = tipo == null ? null : EXTENSIONES.get(tipo.toLowerCase());
        if (extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato no permitido. Usa JPG, PNG o WEBP");
        }

        // Nombre aleatorio: evita choques y que alguien adivine o pise archivos
        String nombre = UUID.randomUUID() + "." + extension;

        try {
            Imagen imagen = new Imagen();
            imagen.setId(nombre);
            imagen.setContentType(tipo.toLowerCase());
            imagen.setDatos(archivo.getBytes());
            imagenRepository.save(imagen);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la imagen");
        }

        return "/api/imagenes/" + nombre;
    }
}
