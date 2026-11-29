package com.mradopciones.backend.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Foto guardada en la base de datos. En Render el disco es temporal y se borra en cada
 * deploy, así que las imágenes se guardan aquí para que sobrevivan a reinicios.
 */
@Entity
@Table(name = "imagenes")
@Getter
@Setter
@NoArgsConstructor
public class Imagen {

    /** UUID + extensión, por ejemplo 3f2a...jpg */
    @Id
    private String id;

    @Column(nullable = false)
    private String contentType;

    @JdbcTypeCode(SqlTypes.VARBINARY)   // bytea en Postgres, varbinary en H2
    @Column(nullable = false, length = 8 * 1024 * 1024)
    private byte[] datos;
}
