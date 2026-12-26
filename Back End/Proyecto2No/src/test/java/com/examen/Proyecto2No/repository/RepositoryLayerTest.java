package com.examen.Proyecto2No.repository;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.JpaRepository;

class RepositoryLayerTest {

    @Test
    void productosRepositoryExtiendeJpaRepository() {
        assertTrue(JpaRepository.class.isAssignableFrom(ProductosRepository.class));
    }

    @Test
    void tiposRepositoryExtiendeJpaRepository() {
        assertTrue(JpaRepository.class.isAssignableFrom(TiposRepository.class));
    }
}
