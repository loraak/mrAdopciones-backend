package com.mradopciones.backend.repositories;

import com.mradopciones.backend.entities.Imagen;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImagenRepository extends JpaRepository<Imagen, String> {
}
