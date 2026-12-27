package net.guilhermejr.sistema.paiservice.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/** Datas de criação e atualização, em UTC como nos demais serviços. */
@Getter
@Setter
@MappedSuperclass
public abstract class Auditoria {

    @Column(nullable = false, updatable = false)
    private LocalDateTime criado;

    @Column(nullable = false)
    private LocalDateTime atualizado;

    @PrePersist
    void aoInserir() {
        criado = LocalDateTime.now(ZoneOffset.UTC);
        atualizado = criado;
    }

    @PreUpdate
    void aoAtualizar() {
        atualizado = LocalDateTime.now(ZoneOffset.UTC);
    }

}
